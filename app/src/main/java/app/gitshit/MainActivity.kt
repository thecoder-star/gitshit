package app.gitshit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

private val Ink = Color(0xFF101114)
private val Panel = Color(0xFF1B1D22)
private val Orange = Color(0xFFFF7139)
private val Muted = Color(0xFF9A9DA6)
data class GitLabProject(val id: Long, val name: String, val path_with_namespace: String, val description: String?, val web_url: String, val default_branch: String?)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Orange, background = Ink, surface = Panel)) { GitShitApp() } } }
}

@Composable
private fun GitShitApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember {
        val key = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(context, "gitshit_secure", key, EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV, EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
    }
    var baseUrl by remember { mutableStateOf(prefs.getString("url", "https://gitlab.com") ?: "https://gitlab.com") }
    var token by remember { mutableStateOf(prefs.getString("token", "") ?: "") }
    var projects by remember { mutableStateOf<List<GitLabProject>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var connected by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun loadProjects() { scope.launch {
        loading = true; error = null
        try {
            val result = withContext(Dispatchers.IO) {
                val host = baseUrl.trim().trimEnd('/')
                require(host.startsWith("https://")) { "Use an HTTPS GitLab URL." }
                val request = Request.Builder().url("$host/api/v4/projects?membership=true&simple=true&per_page=50&order_by=last_activity_at").header("PRIVATE-TOKEN", token.trim()).build()
                OkHttpClient().newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) throw Exception("GitLab returned HTTP ${'$'}{response.code}. Check your URL and token permissions.")
                    val type = object : TypeToken<List<GitLabProject>>() {}.type
                    Gson().fromJson<List<GitLabProject>>(body, type) ?: emptyList()
                }
            }
            projects = result
            prefs.edit().putString("url", baseUrl.trim().trimEnd('/')).putString("token", token.trim()).apply()
            connected = true
        } catch (e: Exception) { error = e.message ?: "Could not connect to GitLab." } finally { loading = false }
    } }
    Column(Modifier.fillMaxSize().background(Ink).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text("Git", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black); Text("Shit", color = Orange, fontSize = 30.sp, fontWeight = FontWeight.Black); Spacer(Modifier.weight(1f)); Text("UNOFFICIAL GITLAB CLIENT", color = Muted, fontSize = 9.sp) }
        Spacer(Modifier.height(24.dp))
        if (!connected) {
            Text("Connect to GitLab", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Use a personal access token with read_api access.", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("GitLab server URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = token, onValueChange = { token = it }, label = { Text("Personal access token") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(14.dp))
            Button(onClick = { loadProjects() }, enabled = token.isNotBlank() && !loading, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Text(if (loading) "Connecting…" else "Connect", fontWeight = FontWeight.Bold) }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("Your projects", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold); Text(baseUrl, color = Muted, fontSize = 12.sp) }; Text("SETTINGS", color = Orange, modifier = Modifier.clickable { connected = false; projects = emptyList() }.padding(8.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(16.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) { items(projects) { project -> Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(16.dp)) { Text(project.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp); Text(project.path_with_namespace, color = Orange, fontSize = 12.sp); if (!project.description.isNullOrBlank()) Text(project.description, color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 7.dp)); Text("Branch: ${'$'}{project.default_branch ?: "—"}", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp)) } } }
            if (projects.isEmpty()) Text("No projects found for this token.", color = Muted)
        }
        error?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 13.sp, modifier = Modifier.padding(top = 14.dp)) }
        Spacer(Modifier.weight(1f)); Text("GitShit 0.1.0 • Built for GitLab", color = Muted, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}
