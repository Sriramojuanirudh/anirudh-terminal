#include <jni.h>

#include <atomic>
#include <cerrno>
#include <csignal>
#include <memory>
#include <mutex>
#include <stdlib.h>
#include <unordered_map>
#include <vector>

#include <fcntl.h>
#include <poll.h>
#include <sys/ioctl.h>
#include <sys/types.h>
#include <sys/wait.h>
#include <termios.h>
#include <unistd.h>

namespace {
struct Session {
    int master_fd;
    pid_t child_pid;
    std::mutex io_mutex;
    bool closed = false;

    Session(int fd, pid_t pid) : master_fd(fd), child_pid(pid) {}
};

std::mutex sessions_mutex;
std::unordered_map<int, std::shared_ptr<Session>> sessions;
std::atomic<int> next_session_handle{1};

std::shared_ptr<Session> find_session(int handle) {
    std::lock_guard<std::mutex> lock(sessions_mutex);
    const auto it = sessions.find(handle);
    return it == sessions.end() ? nullptr : it->second;
}
}  // namespace

extern "C" JNIEXPORT jint JNICALL
Java_com_anirudh_terminal_PtyNative_nativeStart(JNIEnv* /* env */, jobject /* thiz */) {
    const int master = posix_openpt(O_RDWR | O_NOCTTY | O_CLOEXEC);
    if (master < 0) return -errno;

    if (grantpt(master) != 0 || unlockpt(master) != 0) {
        const int error = errno;
        close(master);
        return -error;
    }

    char slave_name[256] = {};
    const int name_error = ptsname_r(master, slave_name, sizeof(slave_name));
    if (name_error != 0) {
        close(master);
        return -name_error;
    }

    winsize initial_size{};
    initial_size.ws_row = 24;
    initial_size.ws_col = 80;
    if (ioctl(master, TIOCSWINSZ, &initial_size) != 0) {
        const int error = errno;
        close(master);
        return -error;
    }

    const pid_t pid = fork();
    if (pid < 0) {
        const int error = errno;
        close(master);
        return -error;
    }

    if (pid == 0) {
        close(master);
        if (setsid() < 0) _exit(126);

        const int slave = open(slave_name, O_RDWR);
        if (slave < 0) _exit(126);
        if (ioctl(slave, TIOCSCTTY, 0) < 0) _exit(126);
        if (dup2(slave, STDIN_FILENO) < 0 ||
            dup2(slave, STDOUT_FILENO) < 0 ||
            dup2(slave, STDERR_FILENO) < 0) {
            _exit(126);
        }
        if (slave > STDERR_FILENO) close(slave);

        char arg0[] = "sh";
        char interactive[] = "-i";
        char term[] = "TERM=xterm-256color";
        char home[] = "HOME=/data/user/0/com.anirudh.terminal/files";
        char path[] = "PATH=/system/bin:/system/xbin";
        char* child_argv[] = {arg0, interactive, nullptr};
        char* child_env[] = {term, path, home, nullptr};
        execve("/system/bin/sh", child_argv, child_env);
        _exit(127);
    }

    const int handle = next_session_handle.fetch_add(1);
    if (handle <= 0) {
        close(master);
        kill(-pid, SIGHUP);
        int status = 0;
        while (waitpid(pid, &status, 0) < 0 && errno == EINTR) {}
        return -EMFILE;
    }

    auto session = std::make_shared<Session>(master, pid);
    {
        std::lock_guard<std::mutex> lock(sessions_mutex);
        sessions.emplace(handle, session);
    }
    return handle;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_anirudh_terminal_PtyNative_nativeRead(
    JNIEnv* env, jobject /* thiz */, jint handle, jbyteArray output, jint timeout_ms) {
    if (output == nullptr) return -EINVAL;
    const auto session = find_session(handle);
    if (!session) return -EBADF;

    std::lock_guard<std::mutex> io_lock(session->io_mutex);
    if (session->closed) return -EBADF;

    const jsize capacity = env->GetArrayLength(output);
    if (capacity <= 0) return 0;

    pollfd descriptor{session->master_fd, POLLIN, 0};
    int ready;
    do {
        ready = poll(&descriptor, 1, timeout_ms < 0 ? -1 : timeout_ms);
    } while (ready < 0 && errno == EINTR);

    if (ready == 0) return 0;
    if (ready < 0) return -errno;
    if ((descriptor.revents & POLLNVAL) != 0) return -EBADF;

    std::vector<jbyte> bytes(static_cast<size_t>(capacity));
    ssize_t count;
    do {
        count = read(session->master_fd, bytes.data(), bytes.size());
    } while (count < 0 && errno == EINTR);

    if (count < 0) return -errno;
    if (count == 0) return -EPIPE;
    env->SetByteArrayRegion(output, 0, static_cast<jsize>(count), bytes.data());
    return env->ExceptionCheck() ? -EFAULT : static_cast<jint>(count);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_anirudh_terminal_PtyNative_nativeWrite(
    JNIEnv* env, jobject /* thiz */, jint handle, jbyteArray input) {
    if (input == nullptr) return -EINVAL;
    const auto session = find_session(handle);
    if (!session) return -EBADF;

    std::lock_guard<std::mutex> io_lock(session->io_mutex);
    if (session->closed) return -EBADF;

    const jsize length = env->GetArrayLength(input);
    if (length > 65536) return -EMSGSIZE;
    std::vector<jbyte> bytes(static_cast<size_t>(length));
    env->GetByteArrayRegion(input, 0, length, bytes.data());
    if (env->ExceptionCheck()) return -EFAULT;

    jsize offset = 0;
    while (offset < length) {
        const ssize_t count = write(
            session->master_fd, bytes.data() + offset,
            static_cast<size_t>(length - offset));
        if (count < 0 && errno == EINTR) continue;
        if (count < 0) return -errno;
        if (count == 0) return -EIO;
        offset += static_cast<jsize>(count);
    }
    return offset;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_anirudh_terminal_PtyNative_nativeResize(
    JNIEnv* /* env */, jobject /* thiz */, jint handle, jint rows, jint columns) {
    const auto session = find_session(handle);
    if (!session) return -EBADF;
    std::lock_guard<std::mutex> io_lock(session->io_mutex);
    if (session->closed) return -EBADF;
    if (rows < 1 || rows > 1000 || columns < 1 || columns > 1000) return -EINVAL;

    winsize size{};
    size.ws_row = static_cast<unsigned short>(rows);
    size.ws_col = static_cast<unsigned short>(columns);
    return ioctl(session->master_fd, TIOCSWINSZ, &size) == 0 ? 0 : -errno;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_anirudh_terminal_PtyNative_nativeSignal(
    JNIEnv* /* env */, jobject /* thiz */, jint handle, jint signal_number) {
    const auto session = find_session(handle);
    if (!session) return -EBADF;
    std::lock_guard<std::mutex> io_lock(session->io_mutex);
    if (session->closed) return -EBADF;
    if (signal_number != SIGINT && signal_number != SIGTERM && signal_number != SIGHUP) return -EINVAL;
    return kill(-session->child_pid, signal_number) == 0 ? 0 : -errno;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_anirudh_terminal_PtyNative_nativeClose(
    JNIEnv* /* env */, jobject /* thiz */, jint handle) {
    std::shared_ptr<Session> session;
    {
        std::lock_guard<std::mutex> lock(sessions_mutex);
        const auto it = sessions.find(handle);
        if (it == sessions.end()) return -EBADF;
        session = it->second;
        sessions.erase(it);
    }

    std::lock_guard<std::mutex> io_lock(session->io_mutex);
    if (session->closed) return 0;
    session->closed = true;
    close(session->master_fd);

    kill(-session->child_pid, SIGHUP);
    int status = 0;
    bool reaped = false;
    for (int attempt = 0; attempt < 20; ++attempt) {
        const pid_t result = waitpid(session->child_pid, &status, WNOHANG);
        if (result == session->child_pid || (result < 0 && errno == ECHILD)) {
            reaped = true;
            break;
        }
        usleep(25000);
    }
    if (!reaped) {
        kill(-session->child_pid, SIGKILL);
        while (waitpid(session->child_pid, &status, 0) < 0 && errno == EINTR) {}
    }
    return 0;
}
