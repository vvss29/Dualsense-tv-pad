package com.example.ps5tvgamepad

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.Executors

@SuppressLint("MissingPermission")
class GamepadHidManager(private val context: Context) {

    companion object {
        private const val TAG = "GamepadHidManager"
        const val GAMEPAD_REPORT_ID = 1
        const val MEDIA_REPORT_ID = 2

        // Combined HID Descriptor:
        // Report ID 1: Standard Gamepad (16 buttons + D-Pad Hat + 4 Analog Axes)
        // Report ID 2: Consumer Control (Volume Up, Volume Down, Mute, Back)
        val GAMEPAD_HID_DESCRIPTOR = byteArrayOf(
            // --- Report ID 1: Gamepad ---
            0x05.toByte(), 0x01.toByte(), // Usage Page (Generic Desktop Ctrls)
            0x09.toByte(), 0x05.toByte(), // Usage (Game Pad)
            0xA1.toByte(), 0x01.toByte(), // Collection (Application)
            0x85.toByte(), GAMEPAD_REPORT_ID.toByte(), // Report ID (1)

            // 16 Buttons (2 bytes)
            0x05.toByte(), 0x09.toByte(), //   Usage Page (Button)
            0x19.toByte(), 0x01.toByte(), //   Usage Minimum (Button 1)
            0x29.toByte(), 0x10.toByte(), //   Usage Maximum (Button 16)
            0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
            0x25.toByte(), 0x01.toByte(), //   Logical Maximum (1)
            0x75.toByte(), 0x01.toByte(), //   Report Size (1)
            0x95.toByte(), 0x10.toByte(), //   Report Count (16)
            0x81.toByte(), 0x02.toByte(), //   Input (Data,Var,Abs)

            // D-Pad Hat Switch (4 bits) + 4 bits padding (1 byte)
            0x05.toByte(), 0x01.toByte(), //   Usage Page (Generic Desktop Ctrls)
            0x09.toByte(), 0x39.toByte(), //   Usage (Hat switch)
            0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
            0x25.toByte(), 0x07.toByte(), //   Logical Maximum (7)
            0x35.toByte(), 0x00.toByte(), //   Physical Minimum (0)
            0x46.toByte(), 0x3B.toByte(), 0x01.toByte(), // Physical Maximum (315)
            0x65.toByte(), 0x14.toByte(), //   Unit (English Rotation)
            0x75.toByte(), 0x04.toByte(), //   Report Size (4)
            0x95.toByte(), 0x01.toByte(), //   Report Count (1)
            0x81.toByte(), 0x42.toByte(), //   Input (Data,Var,Abs,Null)
            0x75.toByte(), 0x04.toByte(), //   Report Size (4)
            0x95.toByte(), 0x01.toByte(), //   Report Count (1)
            0x81.toByte(), 0x03.toByte(), //   Input (Const,Var,Abs)

            // 4 Analog Axes: Left X, Left Y, Right X, Right Y (4 bytes)
            0x05.toByte(), 0x01.toByte(), //   Usage Page (Generic Desktop Ctrls)
            0x09.toByte(), 0x30.toByte(), //   Usage (X)
            0x09.toByte(), 0x31.toByte(), //   Usage (Y)
            0x09.toByte(), 0x32.toByte(), //   Usage (Z)
            0x09.toByte(), 0x35.toByte(), //   Usage (Rz)
            0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
            0x26.toByte(), 0xFF.toByte(), 0x00.toByte(), // Logical Maximum (255)
            0x75.toByte(), 0x08.toByte(), //   Report Size (8)
            0x95.toByte(), 0x04.toByte(), //   Report Count (4)
            0x81.toByte(), 0x02.toByte(), //   Input (Data,Var,Abs)
            0xC0.toByte(),                // End Collection

            // --- Report ID 2: Consumer Control (TV Volume & Back) ---
            0x05.toByte(), 0x0C.toByte(), // Usage Page (Consumer)
            0x09.toByte(), 0x01.toByte(), // Usage (Consumer Control)
            0xA1.toByte(), 0x01.toByte(), // Collection (Application)
            0x85.toByte(), MEDIA_REPORT_ID.toByte(), // Report ID (2)
            0x15.toByte(), 0x00.toByte(), //   Logical Minimum (0)
            0x25.toByte(), 0x01.toByte(), //   Logical Maximum (1)
            0x75.toByte(), 0x01.toByte(), //   Report Size (1)
            0x95.toByte(), 0x04.toByte(), //   Report Count (4)
            0x09.toByte(), 0xE9.toByte(), //   Usage (Volume Increment)
            0x09.toByte(), 0xEA.toByte(), //   Usage (Volume Decrement)
            0x09.toByte(), 0xE2.toByte(), //   Usage (Mute)
            0x0A.toByte(), 0x24.toByte(), 0x02.toByte(), // Usage (AC Back)
            0x81.toByte(), 0x02.toByte(), //   Input (Data,Var,Abs)
            0x75.toByte(), 0x04.toByte(), //   Report Size (4)
            0x95.toByte(), 0x01.toByte(), //   Report Count (1)
            0x81.toByte(), 0x03.toByte(), //   Input (Const,Var,Abs) - 4-bit padding
            0xC0.toByte()                 // End Collection
        )

        // Gamepad Button Bitmasks
        const val BTN_CROSS_A    = 1 shl 0
        const val BTN_CIRCLE_B   = 1 shl 1
        const val BTN_SQUARE_X   = 1 shl 2
        const val BTN_TRIANGLE_Y = 1 shl 3
        const val BTN_L1         = 1 shl 4
        const val BTN_R1         = 1 shl 5
        const val BTN_L2         = 1 shl 6
        const val BTN_R2         = 1 shl 7
        const val BTN_CREATE     = 1 shl 8
        const val BTN_OPTIONS    = 1 shl 9
        const val BTN_L3         = 1 shl 10
        const val BTN_R3         = 1 shl 11
        const val BTN_PS_HOME    = 1 shl 12

        // Consumer Control TV Remote Bitmasks
        const val TV_VOL_UP      = 1 shl 0
        const val TV_VOL_DOWN    = 1 shl 1
        const val TV_MUTE        = 1 shl 2
        const val TV_BACK        = 1 shl 3
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private var hidDevice: BluetoothHidDevice? = null
    private var connectedHost: BluetoothDevice? = null
    private val executor = Executors.newSingleThreadExecutor()

    private val _connectionState = MutableStateFlow("Disconnected")
    val connectionState: StateFlow<String> = _connectionState

    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    val connectedDeviceName: StateFlow<String?> = _connectedDeviceName

    private var buttonMask: Int = 0
    private var mediaMask: Int = 0
    private var hatValue: Int = 8
    private var leftX: Int = 128
    private var leftY: Int = 128
    private var rightX: Int = 128
    private var rightY: Int = 128

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            Log.d(TAG, "HID App registered=$registered")
            if (registered && pluggedDevice != null) {
                hidDevice?.connect(pluggedDevice)
            }
        }

        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            when (state) {
                BluetoothProfile.STATE_CONNECTED -> {
                    connectedHost = device
                    _connectedDeviceName.value = device.name ?: device.address
                    _connectionState.value = "Connected"
                    sendGamepadReport()
                }
                BluetoothProfile.STATE_CONNECTING -> {
                    _connectionState.value = "Connecting..."
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    if (connectedHost?.address == device.address) {
                        connectedHost = null
                        _connectedDeviceName.value = null
                    }
                    _connectionState.value = "Disconnected"
                }
            }
        }
    }

    fun initialize() {
        bluetoothAdapter?.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                if (profile == BluetoothProfile.HID_DEVICE) {
                    hidDevice = proxy as BluetoothHidDevice
                    registerHidApp()
                }
            }

            override fun onServiceDisconnected(profile: Int) {
                if (profile == BluetoothProfile.HID_DEVICE) {
                    hidDevice = null
                }
            }
        }, BluetoothProfile.HID_DEVICE)
    }

    private fun registerHidApp() {
        val sdp = BluetoothHidDeviceAppSdpSettings(
            "DualSense TV Pad",
            "Wireless PS5 Style TV Gamepad",
            "CustomController",
            BluetoothHidDevice.SUBCLASS1_COMBO,
            GAMEPAD_HID_DESCRIPTOR
        )
        val qos = BluetoothHidDeviceAppQosSettings(
            BluetoothHidDeviceAppQosSettings.SERVICE_BEST_EFFORT,
            800, 9, 0, 11250, BluetoothHidDeviceAppQosSettings.MAX
        )
        hidDevice?.registerApp(sdp, null, qos, executor, hidCallback)
    }

    fun getPairedDevices(): List<BluetoothDevice> {
        return bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
    }

    fun connectToHost(device: BluetoothDevice) {
        hidDevice?.connect(device)
    }

    fun setButton(bitmask: Int, pressed: Boolean) {
        buttonMask = if (pressed) {
            buttonMask or bitmask
        } else {
            buttonMask and bitmask.inv()
        }
        sendGamepadReport()
    }

    fun setMediaButton(bitmask: Int, pressed: Boolean) {
        mediaMask = if (pressed) {
            mediaMask or bitmask
        } else {
            mediaMask and bitmask.inv()
        }
        sendMediaReport()
    }

    fun setDpad(hat: Int) {
        hatValue = hat.coerceIn(0, 8)
        sendGamepadReport()
    }

    fun setLeftStick(normX: Float, normY: Float) {
        leftX = ((normX.coerceIn(-1f, 1f) + 1f) * 127.5f).toInt().coerceIn(0, 255)
        leftY = ((normY.coerceIn(-1f, 1f) + 1f) * 127.5f).toInt().coerceIn(0, 255)
        sendGamepadReport()
    }

    fun setRightStick(normX: Float, normY: Float) {
        rightX = ((normX.coerceIn(-1f, 1f) + 1f) * 127.5f).toInt().coerceIn(0, 255)
        rightY = ((normY.coerceIn(-1f, 1f) + 1f) * 127.5f).toInt().coerceIn(0, 255)
        sendGamepadReport()
    }

    private fun sendGamepadReport() {
        val host = connectedHost ?: return
        val device = hidDevice ?: return

        val report = byteArrayOf(
            (buttonMask and 0xFF).toByte(),
            ((buttonMask shr 8) and 0xFF).toByte(),
            (hatValue and 0x0F).toByte(),
            leftX.toByte(),
            leftY.toByte(),
            rightX.toByte(),
            rightY.toByte()
        )
        device.sendReport(host, GAMEPAD_REPORT_ID, report)
    }

    private fun sendMediaReport() {
        val host = connectedHost ?: return
        val device = hidDevice ?: return

        val report = byteArrayOf((mediaMask and 0x0F).toByte())
        device.sendReport(host, MEDIA_REPORT_ID, report)
    }

    fun release() {
        hidDevice?.unregisterApp()
        bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, hidDevice)
    }
}
