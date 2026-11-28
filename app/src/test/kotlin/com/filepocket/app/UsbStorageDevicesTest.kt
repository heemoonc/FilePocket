package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class UsbStorageDevicesTest {
    @Test fun massStorageDeviceMatchesWithoutInterfaces() {
        assertTrue(UsbStorageDevices.matches(8, emptyList()))
    }
    @Test fun compositeCardReaderMatchesItsStorageInterface() {
        assertTrue(UsbStorageDevices.matches(0, listOf(3, 8)))
    }
    @Test fun keyboardsAndCamerasAreNotClaimed() {
        assertFalse(UsbStorageDevices.matches(3, listOf(3)))
        assertFalse(UsbStorageDevices.matches(6, listOf(6)))
        assertFalse(UsbStorageDevices.matches(0, emptyList()))
    }
}
