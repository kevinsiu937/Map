package com.example.project.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.project.network.ApiClient
import com.example.project.network.RegisterRequest
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun RegisterScreen(navController: NavController) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var telephone by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(modifier = Modifier.padding(16.dp)) {
        Text("Register Account", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password (8-20 chars)") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Confirm Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = telephone,
            onValueChange = { telephone = it },
            label = { Text("Telephone (8 digits)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))


        Button(
            onClick = {
                scope.launch {
                    try {
                        val request = RegisterRequest(email, password, confirmPassword, telephone)
                        val response = ApiClient.apiService.register(request)

                        if (response.isSuccessful) {
                            Toast.makeText(context, "Registration Successful", Toast.LENGTH_SHORT).show()
                            navController.popBackStack()
                        } else {

                            val errorBody = response.errorBody()?.string()
                            val errorMessage = try {

                                val json = JSONObject(errorBody ?: "")
                                json.optString("detail", "Registration failed")
                            } catch (e: Exception) {
                                "Registration failed"
                            }


                            val humanMessage = when {
                                errorMessage.contains("value is not a valid email") -> "Please enter a valid email address (e.g. name@cuhk.edu.hk)"
                                errorMessage.contains("Password must be") -> "Password must be 8-20 characters long"
                                errorMessage.contains("Passwords do not match") -> "Passwords do not match"
                                errorMessage.contains("Invalid Telephone") -> "Telephone must be exactly 8 digits"
                                errorMessage.contains("Account is already created") -> "This email is already registered"
                                else -> errorMessage
                            }

                            Toast.makeText(context, humanMessage, Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, "Connection Error: Check your network", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Register")
        }

        Spacer(modifier = Modifier.height(8.dp))


        OutlinedButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Back to Login")
        }
    }
}
