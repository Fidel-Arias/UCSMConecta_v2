package com.ucsm.conecta.ucsmconecta.shared.persistence

import jakarta.persistence.Column
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.MappedSuperclass
import java.time.Instant
import java.util.UUID

@MappedSuperclass
abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    @Column(nullable = false, updatable = false)
    lateinit var code: UUID

    @Column(name = "created_at", nullable = false, updatable = false, insertable = false,)
    lateinit var createdAt: Instant

    @Column(name = "updated_at", insertable = false, updatable = false)
    var updatedAt: Instant? = null
}