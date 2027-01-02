package com.anirudh.terminal

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class IsolatedExecutionServiceTest {
    @Test
    fun serviceUsesDistinctUidAndKeepsExecutionDisabled() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val connected = CountDownLatch(1)
        val responseReceived = CountDownLatch(1)
        val response = AtomicReference<Bundle?>()
        val remote = AtomicReference<Messenger?>()
        val bindingFailure = AtomicReference<String?>()

        val replyMessenger = Messenger(Handler(Looper.getMainLooper()) { message ->
            response.set(message.data)
            responseReceived.countDown()
            true
        })

        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: android.os.IBinder) {
                val service = Messenger(binder)
                remote.set(service)
                connected.countDown()
                try {
                    service.send(Message.obtain(null, SandboxIpcProtocol.MESSAGE_PROBE).apply {
                        replyTo = replyMessenger
                    })
                } catch (_: RemoteException) {
                    responseReceived.countDown()
                }
            }

            override fun onServiceDisconnected(name: ComponentName) {
                remote.set(null)
            }

            override fun onBindingDied(name: ComponentName) {
                bindingFailure.set("Service binding died before the handshake completed")
                connected.countDown()
                responseReceived.countDown()
            }

            override fun onNullBinding(name: ComponentName) {
                bindingFailure.set("Service returned a null binding")
                connected.countDown()
                responseReceived.countDown()
            }
        }

        val bound = context.bindService(
            Intent(context, IsolatedExecutionService::class.java),
            connection,
            Context.BIND_AUTO_CREATE
        )
        assertTrue("Isolated service should bind", bound)
        try {
            assertTrue("Service connection timed out", connected.await(45, TimeUnit.SECONDS))
            assertTrue("Isolation probe timed out", responseReceived.await(15, TimeUnit.SECONDS))
            bindingFailure.get()?.let { throw AssertionError(it) }
            val result = response.get() ?: throw AssertionError("Missing isolation probe response")
            assertEquals(SandboxIpcProtocol.VERSION, result.getInt(SandboxIpcProtocol.KEY_PROTOCOL_VERSION))
            assertTrue("Service must run under a distinct isolated UID", result.getBoolean(SandboxIpcProtocol.KEY_ISOLATED_UID))
            assertFalse("Command execution must remain disabled until the full sandbox is implemented",
                result.getBoolean(SandboxIpcProtocol.KEY_EXECUTION_ENABLED))
            assertFalse("Isolated service must not claim direct network access",
                result.getBoolean(SandboxIpcProtocol.KEY_DIRECT_NETWORK_ENABLED))
            assertFalse("Project file broker must remain disabled until scoped handles are implemented",
                result.getBoolean(SandboxIpcProtocol.KEY_FILE_BROKER_ENABLED))
        } finally {
            context.unbindService(connection)
        }
    }
}
