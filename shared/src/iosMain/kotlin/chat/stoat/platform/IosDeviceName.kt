package chat.stoat.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIDevice
import platform.posix.uname
import platform.posix.utsname

internal fun iosDeviceName(): String {
    val simulated = NSProcessInfo.processInfo.environment["SIMULATOR_MODEL_IDENTIFIER"] as String?
    val identifier = simulated ?: machineIdentifier()
    val name = deviceNames[identifier] ?: UIDevice.currentDevice.model
    return if (simulated != null) "$name ($identifier, Simulator)" else "$name ($identifier)"
}

@OptIn(ExperimentalForeignApi::class)
private fun machineIdentifier(): String = memScoped {
    val info = alloc<utsname>()
    uname(info.ptr)
    info.machine.toKString()
}

// Generated from `xcrun simctl list devicetypes` (Xcode 27)
private val deviceNames = mapOf(
    "iPhone12,1" to "iPhone 11",
    "iPhone12,3" to "iPhone 11 Pro",
    "iPhone12,5" to "iPhone 11 Pro Max",
    "iPhone12,8" to "iPhone SE (2nd generation)",
    "iPhone13,1" to "iPhone 12 mini",
    "iPhone13,2" to "iPhone 12",
    "iPhone13,3" to "iPhone 12 Pro",
    "iPhone13,4" to "iPhone 12 Pro Max",
    "iPhone14,2" to "iPhone 13 Pro",
    "iPhone14,3" to "iPhone 13 Pro Max",
    "iPhone14,4" to "iPhone 13 mini",
    "iPhone14,5" to "iPhone 13",
    "iPhone14,6" to "iPhone SE (3rd generation)",
    "iPhone14,7" to "iPhone 14",
    "iPhone14,8" to "iPhone 14 Plus",
    "iPhone15,2" to "iPhone 14 Pro",
    "iPhone15,3" to "iPhone 14 Pro Max",
    "iPhone15,4" to "iPhone 15",
    "iPhone15,5" to "iPhone 15 Plus",
    "iPhone16,1" to "iPhone 15 Pro",
    "iPhone16,2" to "iPhone 15 Pro Max",
    "iPhone17,1" to "iPhone 16 Pro",
    "iPhone17,2" to "iPhone 16 Pro Max",
    "iPhone17,3" to "iPhone 16",
    "iPhone17,4" to "iPhone 16 Plus",
    "iPhone17,5" to "iPhone 16e",
    "iPhone18,1" to "iPhone 17 Pro",
    "iPhone18,2" to "iPhone 17 Pro Max",
    "iPhone18,3" to "iPhone 17",
    "iPhone18,4" to "iPhone Air",
    "iPhone18,5" to "iPhone 17e",
    "iPhone19,2" to "iPhone 18 Pro",
    "iPhone19,3" to "iPhone 18 Pro Max",
    "iPhone19,4" to "iPhone Duo",
    "iPad8,1" to "iPad Pro (11-inch) (1st generation)",
    "iPad8,2" to "iPad Pro (11-inch) (1st generation)",
    "iPad8,3" to "iPad Pro (11-inch) (1st generation)",
    "iPad8,4" to "iPad Pro (11-inch) (1st generation)",
    "iPad8,5" to "iPad Pro (12.9-inch) (3rd generation)",
    "iPad8,6" to "iPad Pro (12.9-inch) (3rd generation)",
    "iPad8,7" to "iPad Pro (12.9-inch) (3rd generation)",
    "iPad8,8" to "iPad Pro (12.9-inch) (3rd generation)",
    "iPad8,9" to "iPad Pro (11-inch) (2nd generation)",
    "iPad8,10" to "iPad Pro (11-inch) (2nd generation)",
    "iPad8,11" to "iPad Pro (12.9-inch) (4th generation)",
    "iPad8,12" to "iPad Pro (12.9-inch) (4th generation)",
    "iPad11,1" to "iPad mini (5th generation)",
    "iPad11,2" to "iPad mini (5th generation)",
    "iPad11,3" to "iPad Air (3rd generation)",
    "iPad11,4" to "iPad Air (3rd generation)",
    "iPad11,6" to "iPad (8th generation)",
    "iPad11,7" to "iPad (8th generation)",
    "iPad12,1" to "iPad (9th generation)",
    "iPad12,2" to "iPad (9th generation)",
    "iPad13,1" to "iPad Air (4th generation)",
    "iPad13,2" to "iPad Air (4th generation)",
    "iPad13,4" to "iPad Pro (11-inch) (3rd generation)",
    "iPad13,5" to "iPad Pro (11-inch) (3rd generation)",
    "iPad13,6" to "iPad Pro (11-inch) (3rd generation)",
    "iPad13,7" to "iPad Pro (11-inch) (3rd generation)",
    "iPad13,8" to "iPad Pro (12.9-inch) (5th generation)",
    "iPad13,9" to "iPad Pro (12.9-inch) (5th generation)",
    "iPad13,10" to "iPad Pro (12.9-inch) (5th generation)",
    "iPad13,11" to "iPad Pro (12.9-inch) (5th generation)",
    "iPad13,16" to "iPad Air (5th generation)",
    "iPad13,17" to "iPad Air (5th generation)",
    "iPad13,18" to "iPad (10th generation)",
    "iPad13,19" to "iPad (10th generation)",
    "iPad14,1" to "iPad mini (6th generation)",
    "iPad14,2" to "iPad mini (6th generation)",
    "iPad14,3" to "iPad Pro (11-inch) (4th generation)",
    "iPad14,4" to "iPad Pro (11-inch) (4th generation)",
    "iPad14,5" to "iPad Pro (12.9-inch) (6th generation)",
    "iPad14,6" to "iPad Pro (12.9-inch) (6th generation)",
    "iPad14,8" to "iPad Air 11-inch (M2)",
    "iPad14,9" to "iPad Air 11-inch (M2)",
    "iPad14,10" to "iPad Air 13-inch (M2)",
    "iPad14,11" to "iPad Air 13-inch (M2)",
    "iPad15,3" to "iPad Air 11-inch (M3)",
    "iPad15,4" to "iPad Air 11-inch (M3)",
    "iPad15,5" to "iPad Air 13-inch (M3)",
    "iPad15,6" to "iPad Air 13-inch (M3)",
    "iPad15,7" to "iPad (A16)",
    "iPad15,8" to "iPad (A16)",
    "iPad16,1" to "iPad mini (A17 Pro)",
    "iPad16,2" to "iPad mini (A17 Pro)",
    "iPad16,3" to "iPad Pro 11-inch (M4)",
    "iPad16,4" to "iPad Pro 11-inch (M4)",
    "iPad16,5" to "iPad Pro 13-inch (M4)",
    "iPad16,6" to "iPad Pro 13-inch (M4)",
    "iPad16,9" to "iPad Air 11-inch (M4)",
    "iPad16,11" to "iPad Air 13-inch (M4)",
    "iPad17,1" to "iPad Pro 11-inch (M5)",
    "iPad17,2" to "iPad Pro 11-inch (M5)",
    "iPad17,3" to "iPad Pro 13-inch (M5)",
    "iPad17,4" to "iPad Pro 13-inch (M5)",
    "iPad19,2" to "iPad mini (A20 Pro)",
)
