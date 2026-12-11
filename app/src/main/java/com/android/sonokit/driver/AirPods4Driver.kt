package com.android.sonokit.driver

import android.content.Context

class AirPods4Driver(
    deviceId: String,
    deviceName: String,
    macAddress: String,
    context: Context
) : AppleAirPodsDriver(deviceId, deviceName, macAddress, context)
