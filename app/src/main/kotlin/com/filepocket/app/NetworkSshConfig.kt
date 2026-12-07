package com.filepocket.app

import net.schmizz.sshj.DefaultConfig
import net.schmizz.sshj.common.SecurityUtils
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.Signature
import javax.crypto.KeyAgreement

/** Use Android's JCA provider selection; never replace global providers used by Android Keystore. */
internal object NetworkSshConfig {
    @Synchronized fun create(): DefaultConfig {
        SecurityUtils.setSecurityProvider(null)
        SecurityUtils.setRegisterBouncyCastle(false)
        val curve25519 = runCatching {
            KeyAgreement.getInstance("X25519"); KeyPairGenerator.getInstance("X25519"); KeyFactory.getInstance("X25519")
        }.isSuccess
        val ed25519 = runCatching { Signature.getInstance("Ed25519"); KeyFactory.getInstance("Ed25519") }.isSuccess
        return DefaultConfig().apply {
            keyExchangeFactories = keyExchangeFactories.filter { factory ->
                !factory.name.contains("sha1", true) && (!factory.name.contains("curve25519") || curve25519)
            }
            keyAlgorithms = keyAlgorithms.filter { factory ->
                factory.name !in listOf("ssh-rsa", "ssh-dss") && (!factory.name.contains("ed25519") || ed25519)
            }
        }
    }
}
