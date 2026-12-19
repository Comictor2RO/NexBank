package com.nextbank.nexbankbackend.users.internal;

import jakarta.validation.constraints.NotBlank;

record DeleteProfileRequest(@NotBlank(message = "Password cannot be blank") String  password) {

}
