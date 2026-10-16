package org.ucsmconecta.mod.core.security

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccount
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

class TokenStorageIOS : TokenStorage {

    override suspend fun saveTokens(accessToken: String, refreshToken: String?, role: String, id: Long) {
        saveKeychainItem("access_token_mod", accessToken)
        if (refreshToken != null) {
            saveKeychainItem("refresh_token_mod", refreshToken)
        } else {
            deleteKeychainItem("refresh_token_mod")
        }
        saveKeychainItem("role_mod", role)
        saveKeychainItem("id_mod", id.toString())
    }

    override suspend fun getAccessToken(): String? = getKeychainItem("access_token_mod")
    override suspend fun getRefreshToken(): String? = getKeychainItem("refresh_token_mod")
    override suspend fun getRole(): String? = getKeychainItem("role_mod")
    override suspend fun getId(): Long = getKeychainItem("id_mod")?.toLongOrNull() ?: 0L

    override suspend fun clear() {
        deleteKeychainItem("access_token_mod")
        deleteKeychainItem("refresh_token_mod")
        deleteKeychainItem("role_mod")
        deleteKeychainItem("id_mod")
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun saveKeychainItem(account: String, value: String) {
        memScoped {
            val accountData = (account as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return
            val valueData = (value as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return

            val query = CFDictionaryCreateMutable(null, 3, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)

            val kClass = CFBridgingRetain(kSecClass)
            val vClass = CFBridgingRetain(kSecClassGenericPassword)
            val kAccount = CFBridgingRetain(kSecAttrAccount)
            val vAccount = CFBridgingRetain(accountData)
            val kValue = CFBridgingRetain(kSecValueData)
            val vValue = CFBridgingRetain(valueData)

            CFDictionarySetValue(query, kClass, vClass)
            CFDictionarySetValue(query, kAccount, vAccount)
            CFDictionarySetValue(query, kValue, vValue)

            deleteKeychainItem(account)
            SecItemAdd(query, null)

            CFBridgingRelease(kClass)
            CFBridgingRelease(vClass)
            CFBridgingRelease(kAccount)
            CFBridgingRelease(vAccount)
            CFBridgingRelease(kValue)
            CFBridgingRelease(vValue)
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun getKeychainItem(account: String): String? {
        return memScoped {
            val accountData = (account as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return null

            val query = CFDictionaryCreateMutable(null, 4, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)

            val kClass = CFBridgingRetain(kSecClass)
            val vClass = CFBridgingRetain(kSecClassGenericPassword)
            val kAccount = CFBridgingRetain(kSecAttrAccount)
            val vAccount = CFBridgingRetain(accountData)
            val kReturnData = CFBridgingRetain(kSecReturnData)
            val vReturnData = CFBridgingRetain(kCFBooleanTrue)
            val kMatchLimit = CFBridgingRetain(kSecMatchLimit)
            val vMatchLimit = CFBridgingRetain(kSecMatchLimitOne)

            CFDictionarySetValue(query, kClass, vClass)
            CFDictionarySetValue(query, kAccount, vAccount)
            CFDictionarySetValue(query, kReturnData, vReturnData)
            CFDictionarySetValue(query, kMatchLimit, vMatchLimit)

            val result = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(query, result.ptr)

            CFBridgingRelease(kClass)
            CFBridgingRelease(vClass)
            CFBridgingRelease(kAccount)
            CFBridgingRelease(vAccount)
            CFBridgingRelease(kReturnData)
            CFBridgingRelease(vReturnData)
            CFBridgingRelease(kMatchLimit)
            CFBridgingRelease(vMatchLimit)

            if (status == errSecSuccess && result.value != null) {
                val data = CFBridgingRelease(result.value) as? NSData
                if (data != null) {
                    NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString()
                } else null
            } else {
                null
            }
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun deleteKeychainItem(account: String) {
        memScoped {
            val accountData = (account as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return
            val query = CFDictionaryCreateMutable(null, 2, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)

            val kClass = CFBridgingRetain(kSecClass)
            val vClass = CFBridgingRetain(kSecClassGenericPassword)
            val kAccount = CFBridgingRetain(kSecAttrAccount)
            val vAccount = CFBridgingRetain(accountData)

            CFDictionarySetValue(query, kClass, vClass)
            CFDictionarySetValue(query, kAccount, vAccount)

            SecItemDelete(query)

            CFBridgingRelease(kClass)
            CFBridgingRelease(vClass)
            CFBridgingRelease(kAccount)
            CFBridgingRelease(vAccount)
        }
    }
}

actual fun getTokenStorage(): TokenStorage {
    return TokenStorageIOS()
}
