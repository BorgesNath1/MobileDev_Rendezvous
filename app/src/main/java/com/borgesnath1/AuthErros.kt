package com.borgesnath1

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

// Traduz os erros do Firebase Auth (que vêm em inglês) para mensagens para o usuário.
// O Firebase não diz se foi o e-mail ou a senha que errou, de propósito, então
// "e-mail ou senha incorretos" cobre os dois.
fun mensagemDeErroAuth(ex: Exception?, padrao: String): String = when (ex) {
    is FirebaseNetworkException -> "Sem conexão com a internet. Verifique e tente de novo"
    is FirebaseTooManyRequestsException -> "Muitas tentativas. Espere um pouco e tente de novo"
    is FirebaseAuthWeakPasswordException -> "Senha fraca. Use pelo menos 8 caracteres"
    is FirebaseAuthUserCollisionException -> "Esse e-mail já está cadastrado"
    is FirebaseAuthInvalidUserException ->
        if (ex.errorCode == "ERROR_USER_DISABLED") "Essa conta foi desativada"
        else "E-mail ou senha incorretos"
    is FirebaseAuthInvalidCredentialsException ->
        if (ex.errorCode == "ERROR_INVALID_EMAIL") "E-mail inválido"
        else "E-mail ou senha incorretos"
    is FirebaseAuthException -> padrao
    else -> padrao
}
