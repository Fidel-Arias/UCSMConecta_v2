package org.ucsmconecta.mod.core.errors

import java.net.UnknownHostException

actual class ConnectionError actual constructor(message: String) : UnknownHostException(message)