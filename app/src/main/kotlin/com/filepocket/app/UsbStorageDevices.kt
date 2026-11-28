package com.filepocket.app

/** Android applies the same device-or-interface class matching to usb_device_filter.xml. */
internal object UsbStorageDevices {
    fun matches(deviceClass: Int, interfaceClasses: List<Int>): Boolean =
        deviceClass == 8 || interfaceClasses.any { it == 8 }
}
