package com.ucsm.conecta.ucsmconecta.shared.util

import org.springframework.stereotype.Component
import java.security.SecureRandom
import java.time.Clock
import java.util.UUID

@Component
class UuidV7Generator(
    private val clock: Clock = Clock.systemUTC()
) {

    private val secureRandom =
        SecureRandom()

    @Synchronized
    fun generate(): UUID {

        val timestamp =
            clock.millis()

        require(
            timestamp in 0..0xFFFFFFFFFFFFL
        ) {
            "Timestamp fuera del rango UUID v7"
        }

        /*
         * 12 bits aleatorios después de version=7.
         */
        val randA =
            secureRandom.nextInt(1 shl 12)

        /*
         * 62 bits aleatorios para la parte final.
         */
        val randomBytes =
            ByteArray(8)

        secureRandom.nextBytes(
            randomBytes
        )

        var randB = 0L

        for (byte in randomBytes) {
            randB =
                (randB shl 8) or
                        (byte.toLong() and 0xFF)
        }

        /*
         * Solo conservamos 62 bits.
         */
        randB =
            randB and 0x3FFFFFFFFFFFFFFFL

        /*
         * Most Significant Bits:
         *
         * 48 bits timestamp
         * 4 bits version = 7
         * 12 bits random
         */
        val mostSignificantBits =
            (timestamp shl 16) or
                    (0x7L shl 12) or
                    randA.toLong()

        /*
         * Variant RFC 4122 = 10xxxx...
         */
        val leastSignificantBits =
            randB or
                    Long.MIN_VALUE

        return UUID(
            mostSignificantBits,
            leastSignificantBits
        )
    }
}