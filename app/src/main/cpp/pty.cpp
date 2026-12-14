#include <jni.h>

#include <cerrno>
#include <csignal>
#include <cstring>
#include <mutex>
#include <string>
#include <cstdlib>
#include <unordered_map>

#include <fcntl.h>
#include <poll.h>
#include <sys/ioctl.h>
#include <sys/types.h>
#include <sys/wait.h>
#include <termios.h>
#include <unistd.h>

namespace {
std::mutex sessions_mutex;
std::unordered_map<int, pid_t> sessions;

}  // namespace

extern "C" JNIEXPORT jint JNICALL
Java_com_anirudh_terminal_PtyNative_nativeStart(JNIEnv* env, jobject /* thiz */) {
    int master = posix_openpt(O_RDWR | O_NOCTTY | O_CLOEXEC);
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

        // Keep the post-fork path async-signal-safe until execve().
        char arg0[] = "sh";
        char interactive[] = "-i";
        char term[] = "TERM=xterm-256color";
        char path[] = "PATH=/system/bin:/system/xbin";
        char* child_argv[] = {arg0, interactive, nullptr};
        char* child_env[] = {term, path, nullptr};
        execve("/system/bin/sh", child_argv, child_env);
        _exit(127);
    }

    {
        std::lock_guard<std::mutex> lock(sessions_mutex);
        sessions.emplace(master, pid);
    }
    return master;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_anirudh_terminal_PtyNative_nativeRead(
    JNIEnv* env, jobject /* thiz */, jint fd, jbyteArray output, jint timeout_ms) {
    std::unique_lock<std::mutex> session_lock(sessions_mutex);
    if (sessions.find(fd) == sessions.end() || output == nullptr) return -EBADF;

    const jsize capacity = env->GetArrayLength(output);
    if (capacity <= 0) return 0;

    pollfd descriptor{fd, POLLIN, 0};
    int ready;
    do {
        ready = poll(&descriptor, 1, timeout_ms);
    } while (ready < 0 && errno == EINTR);
    if (ready == 0) return 0;
    if (ready < 0) return -errno;
    if ((descriptor.revents & (POLLERR | POLLNVAL)) != 0) return -EIO;

    jbyte* bytes = env->GetByteArrayElements(output, nullptr);
    if (bytes == nullptr) return -ENOMEM;
    ssize_t count;
    do {
        count = read(fd, bytes, static_cast<size_t>(capacity));
    } while (count < 0 && errno == EINTR);
    if (count > 0) env->SetByteArrayRegion(output, 0, static_cast<jsize>(count), bytes);
    env->ReleaseByteArrayElements(output, bytes, JNI_ABORT);
    if (count == 0) return -EPIPE;
    return count < 0 ? -errno : static_cast<jint>(count);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_anirudh_terminal_PtyNative_nativeWrite(
    JNIEnv* env, jobject /* thiz */, jint fd, jbyteArray input) {
    std::unique_lock<std::mutex> session_lock(sessions_mutex);
    if (sessions.find(fd) == sessions.end() || input == nullptr) return -EBADF;
    const jsize length = env->GetArrayLength(input);
    if (length > 65536) return -EMSGSIZE;

    jbyte* bytes = env->GetByteArrayElements(input, nullptr);
    if (bytes == nullptr) return -ENOMEM;

    jsize offset = 0;
    while (offset < length) {
        const ssize_t count = write(fd, bytes + offset, static_cast<size_t>(length - offset));
        if (count < 0 && errno == EINTR) continue;
        if (count < 0) {
            const int error = errno;
            env->ReleaseByteArrayElements(input, bytes, JNI_ABORT);
            return -error;
        }
        offset += static_cast<jsize>(count);
    }
    env->ReleaseByteArrayElements(input, bytes, JNI_ABORT);
    return offset;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_anirudh_terminal_PtyNative_nativeResize(
    JNIEnv* /* env */, jobject /* thiz */, jint fd, jint rows, jint columns) {
    std::lock_guard<std::mutex> session_lock(sessions_mutex);
    if (sessions.find(fd) == sessions.end()) return -EBADF;
    if (rows < 1 || rows > 1000 || columns < 1 || columns > 1000) return -EINVAL;
    winsize size{};
    size.ws_row = static_cast<unsigned short>(rows);
    size.ws_col = static_cast<unsigned short>(columns);
    return ioctl(fd, TIOCSWINSZ, &size) == 0 ? 0 : -errno;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_anirudh_terminal_PtyNative_nativeSignal(
    JNIEnv* /* env */, jobject /* thiz */, jint fd, jint signal_number) {
    std::lock_guard<std::mutex> session_lock(sessions_mutex);
    const auto it = sessions.find(fd);
    if (it == sessions.end() || it->second <= 0) return -EBADF;
    const pid_t pid = it->second;
    if (signal_number != SIGINT && signal_number != SIGTERM && signal_number != SIGHUP) return -EINVAL;
    return kill(-pid, signal_number) == 0 ? 0 : -errno;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_anirudh_terminal_PtyNative_nativeClose(
    JNIEnv* /* env */, jobject /* thiz */, jint fd) {
    pid_t pid = -1;
    {
        std::lock_guard<std::mutex> lock(sessions_mutex);
        const auto it = sessions.find(fd);
        if (it == sessions.end()) return -EBADF;
        pid = it->second;
        sessions.erase(it);
    }

    close(fd);
    if (pid > 0) {
        kill(-pid, SIGHUP);
        int status = 0;
        bool reaped = false;
        for (int attempt = 0; attempt < 20; ++attempt) {
            const pid_t result = waitpid(pid, &status, WNOHANG);
            if (result == pid || (result < 0 && errno == ECHILD)) {
                reaped = true;
                break;
            }
            usleep(25000);
        }
        if (!reaped) {
            kill(-pid, SIGKILL);
            while (waitpid(pid, &status, 0) < 0 && errno == EINTR) {}
        }
    }
    return 0;
}
