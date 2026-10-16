package com.ucsm.conecta.ucsmconecta.shared.security.controller

import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping

@Controller
class LoginViewController {

    @GetMapping("/login")
    fun login(): String {
        return "index"
    }
}
