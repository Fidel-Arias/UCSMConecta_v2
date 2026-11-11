package com.ucsm.conecta.ucsmconecta.shared.exception

import com.ucsm.conecta.ucsmconecta.shared.api.ApiError
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.security.access.AccessDeniedException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException
import java.time.Instant

@RestControllerAdvice
class GlobalExceptionHandler {

    /*
     * IMPORTANTE:
     *
     * Las denegaciones producidas por @PreAuthorize
     * ocurren a nivel de Method Security y pueden llegar
     * al ControllerAdvice.
     */
    @ExceptionHandler(
        AccessDeniedException::class
    )
    fun handleAccessDenied(
        ex: AccessDeniedException,
        request: HttpServletRequest
    ): ResponseEntity<ApiError> {

        return buildResponse(
            status =
                HttpStatus.FORBIDDEN,

            code =
                "ACCESS_DENIED",

            message =
                "No tiene permisos para realizar esta operación",

            request =
                request
        )
    }

    @ExceptionHandler(
        ResourceNotFoundException::class
    )
    fun handleNotFound(
        ex: ResourceNotFoundException,
        request: HttpServletRequest
    ): ResponseEntity<ApiError> {

        return buildResponse(
            status = HttpStatus.NOT_FOUND,
            code = ex.errorCode,
            message = ex.message,
            request = request
        )
    }

    @ExceptionHandler(
        ConflictException::class
    )
    fun handleConflict(
        ex: ConflictException,
        request: HttpServletRequest
    ): ResponseEntity<ApiError> {

        return buildResponse(
            status = HttpStatus.CONFLICT,
            code = ex.errorCode,
            message = ex.message,
            request = request
        )
    }

    @ExceptionHandler(
        BusinessRuleException::class
    )
    fun handleBusinessRule(
        ex: BusinessRuleException,
        request: HttpServletRequest
    ): ResponseEntity<ApiError> {

        return buildResponse(
            status =
                HttpStatus.UNPROCESSABLE_ENTITY,

            code =
                ex.errorCode,

            message =
                ex.message,

            request =
                request
        )
    }

    @ExceptionHandler(
        MethodArgumentNotValidException::class
    )
    fun handleValidation(
        ex: MethodArgumentNotValidException,
        request: HttpServletRequest
    ): ResponseEntity<ApiError> {

        val errors =
            linkedMapOf<String, String>()

        ex.bindingResult
            .fieldErrors
            .forEach { fieldError ->

                errors.putIfAbsent(
                    fieldError.field,
                    fieldError.defaultMessage
                        ?: "Valor inválido"
                )
            }

        val body =
            ApiError(
                timestamp =
                    Instant.now(),

                status =
                    HttpStatus.BAD_REQUEST.value(),

                error =
                    HttpStatus.BAD_REQUEST
                        .reasonPhrase,

                code =
                    "VALIDATION_ERROR",

                message =
                    "Uno o más campos son inválidos",

                path =
                    request.requestURI,

                validationErrors =
                    errors
            )

        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(body)
    }

    @ExceptionHandler(
        ConstraintViolationException::class
    )
    fun handleConstraintViolation(
        ex: ConstraintViolationException,
        request: HttpServletRequest
    ): ResponseEntity<ApiError> {

        val errors =
            ex.constraintViolations
                .associate {
                    it.propertyPath.toString() to
                            it.message
                }

        val body =
            ApiError(
                status =
                    HttpStatus.BAD_REQUEST.value(),

                error =
                    HttpStatus.BAD_REQUEST
                        .reasonPhrase,

                code =
                    "CONSTRAINT_VIOLATION",

                message =
                    "Uno o más parámetros son inválidos",

                path =
                    request.requestURI,

                validationErrors =
                    errors
            )

        return ResponseEntity
            .badRequest()
            .body(body)
    }

    @ExceptionHandler(
        MethodArgumentTypeMismatchException::class
    )
    fun handleTypeMismatch(
        ex: MethodArgumentTypeMismatchException,
        request: HttpServletRequest
    ): ResponseEntity<ApiError> {

        return buildResponse(
            status =
                HttpStatus.BAD_REQUEST,

            code =
                "INVALID_PARAMETER",

            message =
                "El parámetro '${ex.name}' tiene un formato inválido",

            request =
                request
        )
    }

    @ExceptionHandler(
        MissingServletRequestParameterException::class
    )
    fun handleMissingParameter(
        ex: MissingServletRequestParameterException,
        request: HttpServletRequest
    ): ResponseEntity<ApiError> {

        return buildResponse(
            status =
                HttpStatus.BAD_REQUEST,

            code =
                "MISSING_PARAMETER",

            message =
                "Falta el parámetro '${ex.parameterName}'",

            request =
                request
        )
    }

    @ExceptionHandler(
        HttpMessageNotReadableException::class
    )
    fun handleUnreadableBody(
        ex: HttpMessageNotReadableException,
        request: HttpServletRequest
    ): ResponseEntity<ApiError> {

        return buildResponse(
            status =
                HttpStatus.BAD_REQUEST,

            code =
                "INVALID_REQUEST_BODY",

            message =
                "El cuerpo de la solicitud es inválido",

            request =
                request
        )
    }

    @ExceptionHandler(
        DataIntegrityViolationException::class
    )
    fun handleDataIntegrity(
        ex: DataIntegrityViolationException,
        request: HttpServletRequest
    ): ResponseEntity<ApiError> {

        /*
         * No devolvemos ex.message porque puede contener:
         *
         * nombres de tablas
         * constraints
         * SQL
         * valores internos
         */
        return buildResponse(
            status =
                HttpStatus.CONFLICT,

            code =
                "DATA_INTEGRITY_VIOLATION",

            message =
                "La operación entra en conflicto con los datos existentes",

            request =
                request
        )
    }

    /*
     * Un archivo estático que no existe (favicon, fuentes...) es un 404 sin cuerpo.
     * Con el cuerpo ApiError, Spring fallaba al escribirlo por el Content-Type del archivo (woff2, ico)
     * y respondía 500.
     */
    @ExceptionHandler(
        NoResourceFoundException::class
    )
    fun handleNoResource(): ResponseEntity<Void> =
        ResponseEntity.notFound().build()

    @ExceptionHandler(
        Exception::class
    )
    fun handleUnexpected(
        ex: Exception,
        request: HttpServletRequest
    ): ResponseEntity<ApiError> {

        /*
         * Más adelante agregaremos logging estructurado aquí.
         *
         * NUNCA devolver ex.message al cliente.
         */
        return buildResponse(
            status =
                HttpStatus.INTERNAL_SERVER_ERROR,

            code =
                "INTERNAL_ERROR",

            message =
                "Ocurrió un error interno",

            request =
                request
        )
    }

    private fun buildResponse(
        status: HttpStatus,
        code: String,
        message: String,
        request: HttpServletRequest
    ): ResponseEntity<ApiError> {

        val body =
            ApiError(
                status =
                    status.value(),

                error =
                    status.reasonPhrase,

                code =
                    code,

                message =
                    message,

                path =
                    request.requestURI
            )

        return ResponseEntity
            .status(status)
            .body(body)
    }
}