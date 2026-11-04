package com.ucsm.conecta.ucsmconecta.admin.application

import com.ucsm.conecta.ucsmconecta.admin.api.dto.AdminCongressSummary
import com.ucsm.conecta.ucsmconecta.admin.api.dto.AdminUserResponse
import com.ucsm.conecta.ucsmconecta.admin.api.dto.CongressRoleAssignmentInput
import com.ucsm.conecta.ucsmconecta.admin.api.dto.CreateAdminRequest
import com.ucsm.conecta.ucsmconecta.admin.api.dto.UpdateAdminRequest
import com.ucsm.conecta.ucsmconecta.congress.infraestructure.persistence.CongressJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.person.infraestructure.persistence.PersonJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.CongressUserRoleJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.CongressUserRoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.RoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.UserRoleJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.role.infraestructure.persistence.UserRoleJpaRepository
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaEntity
import com.ucsm.conecta.ucsmconecta.identity.user.infraestructure.persistence.UserAccountJpaRepository
import com.ucsm.conecta.ucsmconecta.shared.api.PageResponse
import com.ucsm.conecta.ucsmconecta.shared.exception.ResourceNotFoundException
import com.ucsm.conecta.ucsmconecta.shared.security.authorization.AuthenticatedUserResolver
import com.ucsm.conecta.ucsmconecta.shared.util.UuidV7Generator
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.security.core.Authentication
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class AdminManagementService(
    private val personRepository: PersonJpaRepository,
    private val userAccountRepository: UserAccountJpaRepository,
    private val roleRepository: RoleJpaRepository,
    private val userRoleRepository: UserRoleJpaRepository,
    private val congressRepository: CongressJpaRepository,
    private val congressUserRoleRepository: CongressUserRoleJpaRepository,
    private val authenticatedUserResolver: AuthenticatedUserResolver,
    private val passwordEncoder: PasswordEncoder,
    private val uuidV7Generator: UuidV7Generator
) {

    @Transactional(readOnly = true)
    fun searchAdmins(
        search: String?,
        active: Boolean?,
        page: Int,
        size: Int
    ): PageResponse<AdminUserResponse> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))
        
        val userAccountPage = userAccountRepository.findAdminUserAccounts(
            search = search?.trim()?.takeIf { it.isNotBlank() },
            active = active,
            pageable = pageable
        )

        val adminResponses = userAccountPage.content.map { user ->
            toAdminUserResponse(user, user.person)
        }

        return PageResponse(
            content = adminResponses,
            page = page,
            size = size,
            totalElements = userAccountPage.totalElements,
            totalPages = userAccountPage.totalPages,
            first = userAccountPage.isFirst,
            last = userAccountPage.isLast
        )
    }

    @Transactional(readOnly = true)
    fun getAdminByCode(userCode: UUID): AdminUserResponse {
        val user = userAccountRepository.findByCodeWithPerson(userCode)
            ?: throw ResourceNotFoundException("USER_NOT_FOUND", "Usuario no encontrado")
        return toAdminUserResponse(user, user.person)
    }

    @Transactional
    fun createAdmin(
        request: CreateAdminRequest,
        authentication: Authentication
    ): AdminUserResponse {
        val currentUserId = authenticatedUserResolver.getUserCode(authentication).let { userCode ->
            userAccountRepository.findByCode(userCode)?.id
        }

        val docNum = request.documentNumber.trim()
        val email = request.email.trim()

        // Buscar persona existente o crearla
        var person = personRepository.findByDocumentNumber(docNum)
            ?: personRepository.findByEmailIgnoreCase(email)

        if (person == null) {
            person = personRepository.save(
                PersonJpaEntity(
                    code = uuidV7Generator.generate(),
                    names = request.names.trim(),
                    paternalSurname = request.paternalSurname.trim(),
                    maternalSurname = request.maternalSurname?.trim(),
                    documentNumber = docNum,
                    email = email,
                    isActive = true
                ).apply {
                    createdByUserId = currentUserId
                    updatedByUserId = currentUserId
                }
            )
        } else {
            person.names = request.names.trim()
            person.paternalSurname = request.paternalSurname.trim()
            person.maternalSurname = request.maternalSurname?.trim()
            person.email = email
            person.isActive = true
            person.updatedByUserId = currentUserId
            person = personRepository.save(person)
        }

        // Buscar o crear UserAccount
        var userAccount = userAccountRepository.findByIdentifier(docNum)
            ?: userAccountRepository.findByIdentifier(email)

        if (userAccount == null) {
            val rawPassword = request.password?.takeIf { it.isNotBlank() } ?: docNum
            userAccount = userAccountRepository.save(
                UserAccountJpaEntity(
                    code = uuidV7Generator.generate(),
                    person = person,
                    passwordHash = passwordEncoder.encode(rawPassword)!!,
                    isActive = true
                ).apply {
                    createdByUserId = currentUserId
                    updatedByUserId = currentUserId
                }
            )
        } else {
            if (!request.password.isNullOrBlank()) {
                userAccount.passwordHash = passwordEncoder.encode(request.password)!!
            }
            userAccount.isActive = true
            userAccount.updatedByUserId = currentUserId
            userAccount = userAccountRepository.save(userAccount)
        }

        // Asignar rol global ADMIN si no lo tiene asignado
        val adminRole = roleRepository.findByRoleKey("ADMIN") 
            ?: roleRepository.findByRoleKey("ROLE_ADMIN")
        if (adminRole != null) {
            val userId = requireNotNull(userAccount.id)
            val existingGlobalRoles = userRoleRepository.findActiveRolesByUserId(userId)
            if (existingGlobalRoles.none { it.role.roleKey == adminRole.roleKey }) {
                userRoleRepository.save(
                    UserRoleJpaEntity(
                        user = userAccount,
                        role = adminRole
                    )
                )
            }
        }

        // Asignar congresos y sus roles específicos en ucsm.congress_user_role
        val assignments = resolveAssignments(request.congressRoles, request.congressCodes)
        if (assignments.isNotEmpty()) {
            val userId = requireNotNull(userAccount.id)
            assignments.forEach { assignment ->
                val congress = congressRepository.findByCode(assignment.congressCode)
                val targetRole = roleRepository.findByRoleKey(assignment.roleKey)
                    ?: roleRepository.findByRoleKey("ROLE_${assignment.roleKey}")
                    ?: adminRole

                if (congress != null && targetRole != null) {
                    val congressId = requireNotNull(congress.id)
                    val roleId = requireNotNull(targetRole.id)
                    val existingCur = congressUserRoleRepository.findByUserIdAndCongressIdAndRoleId(userId, congressId, roleId)
                    if (existingCur != null) {
                        existingCur.isActive = true
                        congressUserRoleRepository.save(existingCur)
                    } else {
                        congressUserRoleRepository.save(
                            CongressUserRoleJpaEntity(
                                congress = congress,
                                user = userAccount,
                                role = targetRole,
                                isActive = true
                            )
                        )
                    }
                }
            }
        }

        return toAdminUserResponse(userAccount, person)
    }

    @Transactional
    fun updateAdmin(
        userCode: UUID,
        request: UpdateAdminRequest,
        authentication: Authentication
    ): AdminUserResponse {
        val currentUserId = authenticatedUserResolver.getUserCode(authentication).let { uCode ->
            userAccountRepository.findByCode(uCode)?.id
        }

        val user = userAccountRepository.findByCodeWithPerson(userCode)
            ?: throw ResourceNotFoundException("USER_NOT_FOUND", "Usuario no encontrado")
        val person = user.person

        // Actualizar datos personales
        request.names?.takeIf { it.isNotBlank() }?.let { person.names = it.trim() }
        request.paternalSurname?.takeIf { it.isNotBlank() }?.let { person.paternalSurname = it.trim() }
        request.maternalSurname?.let { person.maternalSurname = it.trim() }
        request.email?.takeIf { it.isNotBlank() }?.let { person.email = it.trim() }
        person.updatedByUserId = currentUserId
        personRepository.save(person)

        // Actualizar datos de usuario
        request.password?.takeIf { it.isNotBlank() }?.let {
            user.passwordHash = passwordEncoder.encode(it)!!
        }
        request.isActive?.let {
            user.isActive = it
            person.isActive = it
        }
        user.updatedByUserId = currentUserId
        userAccountRepository.save(user)

        // Actualizar asignación de congresos y roles
        val inputAssignments = if (request.congressRoles != null) {
            request.congressRoles
        } else if (request.congressCodes != null) {
            request.congressCodes.map { CongressRoleAssignmentInput(congressCode = it, roleKey = "ADMIN") }
        } else {
            null
        }

        if (inputAssignments != null) {
            val userId = requireNotNull(user.id)
            val existingRoles = congressUserRoleRepository.findByUserId(userId)
            
            val activeKeys = inputAssignments.map { "${it.congressCode}_${it.roleKey}" }.toSet()

            // Desactivar congresos/roles no presentes en la nueva lista
            existingRoles.forEach { cur ->
                val key = "${cur.congress.code}_${cur.role.roleKey}"
                if (!activeKeys.contains(key)) {
                    cur.isActive = false
                    congressUserRoleRepository.save(cur)
                }
            }

            // Activar o crear roles presentes
            inputAssignments.forEach { assignment ->
                val congress = congressRepository.findByCode(assignment.congressCode)
                val targetRole = roleRepository.findByRoleKey(assignment.roleKey)
                    ?: roleRepository.findByRoleKey("ROLE_${assignment.roleKey}")
                
                if (congress != null && targetRole != null) {
                    val congressId = requireNotNull(congress.id)
                    val roleId = requireNotNull(targetRole.id)
                    val existingCur = congressUserRoleRepository.findByUserIdAndCongressIdAndRoleId(userId, congressId, roleId)
                    if (existingCur != null) {
                        existingCur.isActive = true
                        congressUserRoleRepository.save(existingCur)
                    } else {
                        congressUserRoleRepository.save(
                            CongressUserRoleJpaEntity(
                                congress = congress,
                                user = user,
                                role = targetRole,
                                isActive = true
                            )
                        )
                    }
                }
            }
        }

        return toAdminUserResponse(user, person)
    }

    private fun resolveAssignments(
        rolesInput: List<CongressRoleAssignmentInput>,
        codesInput: List<UUID>
    ): List<CongressRoleAssignmentInput> {
        if (rolesInput.isNotEmpty()) return rolesInput
        return codesInput.map { CongressRoleAssignmentInput(congressCode = it, roleKey = "ADMIN") }
    }

    private fun toAdminUserResponse(user: UserAccountJpaEntity, person: PersonJpaEntity): AdminUserResponse {
        val userId = requireNotNull(user.id)
        
        val globalRoles = userRoleRepository.findActiveRolesByUserId(userId)
            .map { it.role.roleKey }
            .toSet()

        val congressRoles = congressUserRoleRepository.findByUserId(userId)

        val assignedCongresses = congressRoles
            .filter { it.isActive && it.congress.isActive }
            .map { cur ->
                AdminCongressSummary(
                    code = cur.congress.code,
                    acronym = cur.congress.acronym,
                    name = cur.congress.name,
                    roleKey = cur.role.roleKey,
                    roleName = cur.role.name
                )
            }

        val allRoles = (globalRoles + congressRoles.filter { it.isActive }.map { it.role.roleKey }).toMutableSet()
        if (allRoles.isEmpty()) {
            allRoles.add("ADMIN")
        }

        val fullName = listOfNotNull(person.names, person.paternalSurname, person.maternalSurname)
            .joinToString(" ")

        return AdminUserResponse(
            userCode = user.code,
            personCode = person.code,
            names = person.names,
            paternalSurname = person.paternalSurname,
            maternalSurname = person.maternalSurname,
            fullName = fullName,
            documentNumber = person.documentNumber,
            email = person.email,
            isActive = user.isActive && person.isActive,
            roles = allRoles,
            assignedCongresses = assignedCongresses
        )
    }
}
