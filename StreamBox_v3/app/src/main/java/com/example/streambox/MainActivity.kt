package com.example.streambox

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import retrofit2.*
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

const val API_KEY = "2ce00cd9ff3820d847b0d48faf629bea"

val NetflixRed   = Color(0xFFE50914)
val NetflixDark  = Color(0xFF0A0A0A)
val NetflixGray  = Color(0xFF1E1E1E)
val NetflixGray2 = Color(0xFF2C2C2C)
val NetflixLight = Color(0xFFB3B3B3)
val NetflixWhite = Color(0xFFFFFFFF)
val Gold         = Color(0xFFFFD700)
val GoldLight    = Color(0xFFFFC107)

data class Movie(
    val id: Int, val title: String,
    val poster_path: String?, val backdrop_path: String?,
    val overview: String = "", val vote_average: Double = 0.0,
    val release_date: String = "", val genre_ids: List<Int> = emptyList()
)
data class MovieResponse(val results: List<Movie>)
data class VideoResult(val key: String, val site: String, val type: String, val official: Boolean = false)
data class VideoResponse(val results: List<VideoResult>)

val GENRES = mapOf(28 to "Action", 12 to "Adventure", 16 to "Animation", 35 to "Comedy",
    80 to "Crime", 18 to "Drama", 14 to "Fantasy", 27 to "Horror", 9648 to "Mystery",
    10749 to "Romance", 878 to "Sci-Fi", 53 to "Thriller", 37 to "Western")

val FALLBACK_MOVIES = listOf(
    Movie(299536, "Avengers: Infinity War", "/7WsyChQLEftFiDOVTGkv3hFpyyt.jpg", "/lmZFxXgJE3vgrciwuDib0N9CfAM.jpg", "The Avengers battle Thanos to prevent him collecting all six Infinity Stones.", 8.3, "2018-04-27", listOf(28,12,878)),
    Movie(299534, "Avengers: Endgame", "/or06FN3Dka5tukK1e9sl16pB3iy.jpg", "/7RyHsO4yDXtBv1zUU3mTpHeQ0d5.jpg", "The Avengers assemble once more to reverse Thanos's catastrophic actions.", 8.4, "2019-04-26", listOf(28,12,878)),
    Movie(155, "The Dark Knight", "/qJ2tW6WMUDux911r6m7haRef0WH.jpg", "/hkBaDkMWbLaf8B1lsWsKX7Ew3Xq.jpg", "Batman raises the stakes in his war on crime with the Joker.", 9.0, "2008-07-18", listOf(28,18,80)),
    Movie(27205, "Inception", "/9gk7adHYeDvHkCSEqAvQNLV5Uge.jpg", "/s3TBrRGB1iav7gFOCNx3H31MoES.jpg", "A thief who steals corporate secrets through dream-sharing is given one last job.", 8.8, "2010-07-16", listOf(28,878,53)),
    Movie(157336, "Interstellar", "/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg", "/rAiYTfKGqDCRIIqo664sY9XZIvQ.jpg", "A team of explorers travel through a wormhole in space.", 8.6, "2014-11-07", listOf(878,12,18)),
    Movie(550, "Fight Club", "/pB8BM7pdSp6B6Ih7QZ4DrQ3PmJK.jpg", "/52AfXWuXCHn3UjD17rBruA9f5qb.jpg", "An insomniac office worker and a devil-may-care soapmaker form an underground fight club.", 8.8, "1999-10-15", listOf(18,53,80)),
    Movie(278, "The Shawshank Redemption", "/q6y0Go1tsGEsmtFryDOJo3dEmqu.jpg", "/kXfqcdQKsToO0OUXHcrrNCHDBaR.jpg", "Two imprisoned men bond over years, finding solace and eventual redemption.", 9.3, "1994-09-23", listOf(18,80)),
    Movie(238, "The Godfather", "/3bhkrj58Vtu7enYsLegHnDcdh9b.jpg", "/tmU7GeKVybMWFButWEGl2M4GeiP.jpg", "The aging patriarch of an organized crime dynasty transfers control to his reluctant son.", 9.2, "1972-03-15", listOf(18,80)),
    Movie(680, "Pulp Fiction", "/d5iIlFn5s0ImszYzBPb8JPIfbXD.jpg", "/suaEOtk1N1sgg2MTM7oZd2cfVp3.jpg", "The lives of mob hitmen, boxers, and criminals intertwine in four tales.", 8.9, "1994-10-14", listOf(80,18,53)),
    Movie(603, "The Matrix", "/f89U3ADr1oiB1s9GkdPOEpXUk5H.jpg", "/lZpWprJqbIFNEMHKoqeHDaoqMSv.jpg", "A hacker discovers the shocking true nature of his reality.", 8.7, "1999-03-31", listOf(28,878)),
    Movie(438631, "Dune", "/d5NXSklpcKDFYaR2V9trS1BqXMK.jpg", "/jYEW5xZkZk2WTrdbMGAPFuBqbDc.jpg", "Paul Atreides leads nomadic tribes in a war to free their desert world.", 8.0, "2021-10-22", listOf(878,12)),
    Movie(245891, "John Wick", "/fZPSd91yGE9fCcCe6OoQc6gqbGD.jpg", "/umB5bB1Gp78ker6aYn41GRIeOxw.jpg", "A retired hitman seeks vengeance for his murdered dog.", 7.4, "2014-10-24", listOf(28,53,80)),
    Movie(361743, "Top Gun: Maverick", "/62HCnUTziyWcpDaBO2i1DX17ljH.jpg", "/odJ4hx6g6vBt4lBWKFD1tI8WS4x.jpg", "A top naval aviator pushes the limits as he trains a new generation.", 8.3, "2022-05-27", listOf(28,12,18)),
    Movie(634649, "Spider-Man: No Way Home", "/1g0dhYtq4irTY1GPXvft6k4YLjm.jpg", "/iQFcwSGbZXMkeyKrxbPnwnRo5fl.jpg", "Spider-Man seeks help from Doctor Strange when his identity is revealed.", 8.2, "2021-12-17", listOf(28,12,878))
)

interface TmdbApi {
    @GET("3/movie/popular")
    suspend fun getPopular(@Query("api_key") key: String = API_KEY): MovieResponse
    @GET("3/movie/top_rated")
    suspend fun getTopRated(@Query("api_key") key: String = API_KEY): MovieResponse
    @GET("3/trending/movie/week")
    suspend fun getTrending(@Query("api_key") key: String = API_KEY): MovieResponse
    @GET("3/movie/{id}/videos")
    suspend fun getVideos(@Path("id") id: Int, @Query("api_key") key: String = API_KEY): VideoResponse
    @GET("3/search/movie")
    suspend fun searchMovies(@Query("api_key") key: String = API_KEY, @Query("query") query: String): MovieResponse
}

object RetrofitInstance {
    val api: TmdbApi by lazy {
        Retrofit.Builder().baseUrl("https://api.themoviedb.org/")
            .client(OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create()).build().create(TmdbApi::class.java)
    }
}

fun posterUrl(path: String?) = if (!path.isNullOrEmpty()) "https://image.tmdb.org/t/p/w500$path" else ""
fun backdropUrl(path: String?) = if (!path.isNullOrEmpty()) "https://image.tmdb.org/t/p/w780$path" else ""
fun ytUrl(key: String) = "https://www.youtube.com/watch?v=$key"
fun ytSearch(q: String) = "https://www.youtube.com/results?search_query=${Uri.encode(q)}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { StreamBoxApp() } }
}

enum class RootScreen { SPLASH, LOGIN, MAIN }
enum class HomeTab { HOME, SEARCH, PROFILE }

@Composable
fun StreamBoxApp() {
    var root by remember { mutableStateOf(RootScreen.SPLASH) }
    LaunchedEffect(Unit) { delay(2400); root = RootScreen.LOGIN }
    AnimatedContent(root, transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(400)) }) { s ->
        when (s) {
            RootScreen.SPLASH -> SplashScreen()
            RootScreen.LOGIN  -> LoginScreen { root = RootScreen.MAIN }
            RootScreen.MAIN   -> MainApp()
        }
    }
}

@Composable
fun SplashScreen() {
    val inf = rememberInfiniteTransition(label = "s")
    val sc by inf.animateFloat(0.9f, 1.1f, infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sc")
    val al by inf.animateFloat(0.5f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "al")
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF1a0000), Color(0xFF0A0A0A), Color.Black))), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(90.dp).scale(sc).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(NetflixRed, Color(0xFF8B0000)))), Alignment.Center) {
                Text("▶", color = Color.White, fontSize = 38.sp)
            }
            Spacer(Modifier.height(22.dp))
            Text("STREAMBOX", color = NetflixRed.copy(al), fontSize = 40.sp, fontWeight = FontWeight.Black, letterSpacing = 8.sp)
            Spacer(Modifier.height(8.dp))
            Text("Unlimited Entertainment", color = NetflixLight.copy(0.65f), fontSize = 13.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(48.dp))
            CircularProgressIndicator(color = NetflixRed, modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
fun LoginScreen(onLogin: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var pwVisible by remember { mutableStateOf(false) }
    var emailErr by remember { mutableStateOf("") }
    var pwErr by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(false) }

    fun validate(): Boolean {
        emailErr = ""; pwErr = ""
        if (!email.contains("@") || email.isBlank()) { emailErr = "Enter a valid email address"; return false }
        if (password.length < 4) { pwErr = "Password must be at least 4 characters"; return false }
        return true
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0D0D0D), Color(0xFF1A0000), Color(0xFF0A0A0A))))) {
        Column(Modifier.fillMaxSize().padding(horizontal = 26.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(64.dp))
            Box(Modifier.size(76.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(NetflixRed, Color(0xFF8B0000)))), Alignment.Center) {
                Text("▶", color = Color.White, fontSize = 30.sp)
            }
            Spacer(Modifier.height(16.dp))
            Text("STREAMBOX", color = NetflixRed, fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
            Text("Your world of entertainment", color = NetflixLight.copy(0.55f), fontSize = 12.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(40.dp))
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(Color(0xFF161616)), shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(24.dp), border = BorderStroke(1.dp, Color.White.copy(0.07f))) {
                Column(Modifier.padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Welcome Back", color = NetflixWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Sign in to continue watching", color = NetflixLight.copy(0.55f), fontSize = 13.sp)
                    Spacer(Modifier.height(28.dp))

                    OutlinedTextField(
                        value = email, onValueChange = { email = it; emailErr = "" },
                        label = { Text("Email address") },
                        leadingIcon = { Icon(Icons.Default.Email, null, tint = if (emailErr.isNotEmpty()) NetflixRed else NetflixLight.copy(0.5f), modifier = Modifier.size(20.dp)) },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        isError = emailErr.isNotEmpty(),
                        supportingText = { if (emailErr.isNotEmpty()) Text(emailErr, color = NetflixRed, fontSize = 12.sp) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NetflixRed, unfocusedBorderColor = Color(0xFF3A3A3A), focusedLabelColor = NetflixRed, unfocusedLabelColor = NetflixLight.copy(0.45f), focusedTextColor = NetflixWhite, unfocusedTextColor = NetflixWhite, cursorColor = NetflixRed, errorBorderColor = NetflixRed, focusedContainerColor = Color(0xFF1E1E1E), unfocusedContainerColor = Color(0xFF1A1A1A)),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = password, onValueChange = { password = it; pwErr = "" },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, null, tint = if (pwErr.isNotEmpty()) NetflixRed else NetflixLight.copy(0.5f), modifier = Modifier.size(20.dp)) },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (pwVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = { IconButton(onClick = { pwVisible = !pwVisible }) { Icon(if (pwVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff, null, tint = NetflixLight.copy(0.5f), modifier = Modifier.size(20.dp)) } },
                        isError = pwErr.isNotEmpty(),
                        supportingText = { if (pwErr.isNotEmpty()) Text(pwErr, color = NetflixRed, fontSize = 12.sp) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NetflixRed, unfocusedBorderColor = Color(0xFF3A3A3A), focusedLabelColor = NetflixRed, unfocusedLabelColor = NetflixLight.copy(0.45f), focusedTextColor = NetflixWhite, unfocusedTextColor = NetflixWhite, cursorColor = NetflixRed, errorBorderColor = NetflixRed, focusedContainerColor = Color(0xFF1E1E1E), unfocusedContainerColor = Color(0xFF1A1A1A)),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { rememberMe = !rememberMe }) {
                            Checkbox(checked = rememberMe, onCheckedChange = { rememberMe = it }, colors = CheckboxDefaults.colors(checkedColor = NetflixRed, uncheckedColor = NetflixLight.copy(0.35f)))
                            Text("Remember me", color = NetflixLight.copy(0.65f), fontSize = 12.sp)
                        }
                        TextButton(onClick = {}) { Text("Forgot password?", color = NetflixRed, fontSize = 12.sp, fontWeight = FontWeight.Medium) }
                    }
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = { if (validate()) { loading = true; onLogin() } },
                        Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(NetflixRed, disabledContainerColor = NetflixRed.copy(0.5f)),
                        shape = RoundedCornerShape(12.dp), enabled = !loading
                    ) {
                        if (loading) { CircularProgressIndicator(color = NetflixWhite, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp) }
                        else { Icon(Icons.Default.Login, null, tint = NetflixWhite, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text("Sign In", color = NetflixWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(Modifier.weight(1f), color = Color(0xFF2E2E2E))
                        Text("  or  ", color = NetflixLight.copy(0.35f), fontSize = 12.sp)
                        HorizontalDivider(Modifier.weight(1f), color = Color(0xFF2E2E2E))
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { onLogin() }, Modifier.weight(1f).height(46.dp), border = BorderStroke(1.dp, Color(0xFF2E2E2E)), shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.outlinedButtonColors(Color(0xFF1A1A1A))) { Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.Black, fontSize = 16.sp); Spacer(Modifier.width(6.dp)); Text("Google", color = NetflixLight.copy(0.75f), fontSize = 13.sp) }
                        OutlinedButton(onClick = { onLogin() }, Modifier.weight(1f).height(46.dp), border = BorderStroke(1.dp, Color(0xFF2E2E2E)), shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.outlinedButtonColors(Color(0xFF1A1A1A))) { Text("f", color = Color(0xFF1877F2), fontWeight = FontWeight.Black, fontSize = 16.sp); Spacer(Modifier.width(6.dp)); Text("Facebook", color = NetflixLight.copy(0.75f), fontSize = 13.sp) }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.Center) {
                        Text("Don't have an account? ", color = NetflixLight.copy(0.55f), fontSize = 13.sp)
                        Text("Sign Up", color = NetflixRed, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onLogin() })
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("Any email + 4+ char password works", color = Color(0xFF404040), fontSize = 11.sp)
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
fun MainApp() {
    var popular     by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var topRated    by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var trending    by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var myList      by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var apiError    by remember { mutableStateOf(false) }
    var selected    by remember { mutableStateOf<Movie?>(null) }
    var tab         by remember { mutableStateOf(HomeTab.HOME) }

    BackHandler(enabled = selected != null) { selected = null }

    LaunchedEffect(Unit) {
        try {
            coroutineScope {
                val p  = async { RetrofitInstance.api.getPopular().results }
                val t  = async { RetrofitInstance.api.getTopRated().results }
                val tr = async { RetrofitInstance.api.getTrending().results }
                popular = p.await(); topRated = t.await(); trending = tr.await()
            }
        } catch (e: Exception) {
            apiError = true; popular = FALLBACK_MOVIES; topRated = FALLBACK_MOVIES.reversed(); trending = FALLBACK_MOVIES.shuffled()
        }
    }

    AnimatedContent(
        selected,
        transitionSpec = {
            if (targetState != null) slideInHorizontally { it } + fadeIn(tween(280)) togetherWith slideOutHorizontally { -it / 3 } + fadeOut(tween(200))
            else slideInHorizontally { -it / 3 } + fadeIn(tween(280)) togetherWith slideOutHorizontally { it } + fadeOut(tween(200))
        }
    ) { movie ->
        if (movie != null) {
            DetailScreen(movie, myList.any { it.id == movie.id }, onBack = { selected = null }) { m ->
                myList = if (myList.any { it.id == m.id }) myList.filter { it.id != m.id } else myList + m
            }
        } else {
            Scaffold(containerColor = NetflixDark, bottomBar = { BottomBar(tab) { tab = it } }) { pad ->
                when (tab) {
                    HomeTab.HOME    -> HomeScreen(popular, topRated, trending, pad, apiError) { selected = it }
                    HomeTab.SEARCH  -> SearchScreen((popular + topRated + trending).distinctBy { it.id }, pad) { selected = it }
                    HomeTab.PROFILE -> ProfileScreen(myList, pad) { selected = it }
                }
            }
        }
    }
}

@Composable
fun BottomBar(tab: HomeTab, onTab: (HomeTab) -> Unit) {
    NavigationBar(containerColor = Color(0xFF0C0C0C), tonalElevation = 0.dp, modifier = Modifier.height(68.dp)) {
        listOf(Triple("Home", Icons.Default.Home, HomeTab.HOME), Triple("Search", Icons.Default.Search, HomeTab.SEARCH), Triple("Profile", Icons.Default.Person, HomeTab.PROFILE)).forEach { (label, icon, t) ->
            NavigationBarItem(
                selected = tab == t, onClick = { onTab(t) },
                icon = { Box(contentAlignment = Alignment.Center) { if (tab == t) Box(Modifier.size(38.dp).clip(CircleShape).background(NetflixRed.copy(0.15f))); Icon(icon, null, tint = if (tab == t) NetflixRed else NetflixLight.copy(0.45f), modifier = Modifier.size(22.dp)) } },
                label = { Text(label, color = if (tab == t) NetflixRed else NetflixLight.copy(0.45f), fontSize = 10.sp, fontWeight = if (tab == t) FontWeight.Bold else FontWeight.Normal) },
                colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent)
            )
        }
    }
}

@Composable
fun HomeScreen(popular: List<Movie>, topRated: List<Movie>, trending: List<Movie>, pad: PaddingValues, apiError: Boolean, onClick: (Movie) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(pad).background(NetflixDark), contentPadding = PaddingValues(bottom = 16.dp)) {
        if (apiError) item {
            Row(Modifier.fillMaxWidth().background(Color(0xFF2A1500)).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, null, tint = GoldLight, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("TMDB unreachable. Showing demo content.", color = GoldLight, fontSize = 12.sp)
            }
        }
        item { HeroBanner(trending.firstOrNull() ?: popular.firstOrNull(), onClick) }
        item { CategoryChips() }
        item { MovieRow("🔥 Trending Now", trending, onClick) }
        item { MovieRow("🎬 Popular on StreamBox", popular, onClick) }
        item { MovieRow("⭐ Top Rated", topRated, onClick) }
        val action = (popular + trending).distinctBy { it.id }.filter { it.genre_ids.any { g -> g in listOf(28, 53) } }
        if (action.isNotEmpty()) item { MovieRow("💥 Action & Thriller", action, onClick) }
        val drama = (popular + topRated).distinctBy { it.id }.filter { it.genre_ids.any { g -> g in listOf(18, 80) } }
        if (drama.isNotEmpty()) item { MovieRow("🎭 Drama & Crime", drama, onClick) }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
fun CategoryChips() {
    val chips = listOf("All", "TV Shows", "Movies", "New & Hot", "My List", "Action", "Drama")
    var selected by remember { mutableStateOf(0) }
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(chips) { i, chip ->
            val isSel = selected == i
            Box(Modifier.clip(RoundedCornerShape(20.dp)).background(if (isSel) NetflixRed else NetflixGray2).clickable { selected = i }.padding(horizontal = 16.dp, vertical = 7.dp)) {
                Text(chip, color = if (isSel) NetflixWhite else NetflixLight.copy(0.8f), fontSize = 13.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
fun HeroBanner(movie: Movie?, onClick: (Movie) -> Unit) {
    if (movie == null) { Box(Modifier.fillMaxWidth().height(500.dp).background(NetflixDark)); return }
    Box(Modifier.fillMaxWidth().height(510.dp)) {
        Image(rememberAsyncImagePainter(backdropUrl(movie.backdrop_path).ifEmpty { posterUrl(movie.poster_path) }), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(0.35f), Color.Transparent, Color.Transparent, NetflixDark.copy(0.85f), NetflixDark))))
        Row(Modifier.fillMaxWidth().padding(16.dp, 14.dp).align(Alignment.TopStart), verticalAlignment = Alignment.CenterVertically) {
            Text("STREAMBOX", color = NetflixRed, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = {}) { Icon(Icons.Default.Notifications, null, tint = NetflixWhite, modifier = Modifier.size(24.dp)) }
            IconButton(onClick = {}) { Icon(Icons.Default.AccountCircle, null, tint = NetflixWhite, modifier = Modifier.size(24.dp)) }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            if (movie.genre_ids.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    movie.genre_ids.take(3).forEach { gid -> GENRES[gid]?.let { Box(Modifier.clip(RoundedCornerShape(4.dp)).background(Color.White.copy(0.15f)).padding(horizontal = 8.dp, vertical = 3.dp)) { Text(it, color = NetflixWhite, fontSize = 10.sp) } } }
                }
                Spacer(Modifier.height(8.dp))
            }
            Text(movie.title, color = NetflixWhite, fontSize = 28.sp, fontWeight = FontWeight.Black, maxLines = 2, lineHeight = 33.sp)
            if (movie.overview.isNotEmpty()) { Spacer(Modifier.height(6.dp)); Text(movie.overview, color = NetflixLight.copy(0.82f), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 19.sp) }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onClick(movie) }, colors = ButtonDefaults.buttonColors(NetflixWhite), shape = RoundedCornerShape(6.dp), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)) {
                    Icon(Icons.Default.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(4.dp)); Text("Play", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                OutlinedButton(onClick = { onClick(movie) }, border = BorderStroke(1.5.dp, NetflixWhite.copy(0.8f)), shape = RoundedCornerShape(6.dp), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), colors = ButtonDefaults.outlinedButtonColors(Color.Black.copy(0.3f))) {
                    Icon(Icons.Default.Info, null, tint = NetflixWhite, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("More Info", color = NetflixWhite, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
fun MovieRow(title: String, movies: List<Movie>, onClick: (Movie) -> Unit) {
    if (movies.isEmpty()) return
    Column(Modifier.padding(vertical = 10.dp)) {
        Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = NetflixWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Text("See all", color = NetflixRed, fontSize = 12.sp)
            Icon(Icons.Default.ChevronRight, null, tint = NetflixRed, modifier = Modifier.size(16.dp))
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(movies, key = { it.id }) { MovieCard(it, onClick) }
        }
    }
}

@Composable
fun MovieCard(movie: Movie, onClick: (Movie) -> Unit) {
    Box(Modifier.width(120.dp).height(178.dp).clip(RoundedCornerShape(8.dp)).clickable { onClick(movie) }) {
        Image(rememberAsyncImagePainter(posterUrl(movie.poster_path)), movie.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (movie.vote_average > 0) {
            Row(Modifier.align(Alignment.TopEnd).padding(5.dp).clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(0.75f)).padding(horizontal = 5.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, null, tint = Gold, modifier = Modifier.size(10.dp)); Spacer(Modifier.width(2.dp)); Text("%.1f".format(movie.vote_average), color = NetflixWhite, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        Box(Modifier.fillMaxWidth().align(Alignment.BottomStart).background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.9f)))).padding(6.dp)) {
            Text(movie.title, color = NetflixWhite, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 14.sp)
        }
    }
}

@Composable
fun SearchScreen(allMovies: List<Movie>, pad: PaddingValues, onClick: (Movie) -> Unit) {
    var query by remember { mutableStateOf("") }
    var apiResults by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }

    val local = remember(query, allMovies) { if (query.isBlank()) allMovies.take(24) else allMovies.filter { it.title.contains(query, true) } }
    val display = if (apiResults.isNotEmpty()) apiResults else local

    LaunchedEffect(query) {
        if (query.length >= 2) {
            job?.cancel(); job = scope.launch {
                delay(380); isSearching = true
                try { apiResults = RetrofitInstance.api.searchMovies(query = query).results } catch (_: Exception) { apiResults = emptyList() }
                isSearching = false
            }
        } else { apiResults = emptyList() }
    }

    Column(Modifier.padding(pad).fillMaxSize().background(NetflixDark)) {
        Spacer(Modifier.height(14.dp))
        Text("Search", color = NetflixWhite, fontSize = 24.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("Movies, genres, actors...", color = NetflixLight.copy(0.45f)) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            leadingIcon = { Icon(Icons.Default.Search, null, tint = NetflixLight.copy(0.55f)) },
            trailingIcon = { if (isSearching) CircularProgressIndicator(color = NetflixRed, modifier = Modifier.size(18.dp), strokeWidth = 2.dp) else if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, null, tint = NetflixLight.copy(0.55f)) } },
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NetflixRed, unfocusedBorderColor = Color(0xFF2E2E2E), focusedTextColor = NetflixWhite, unfocusedTextColor = NetflixWhite, cursorColor = NetflixRed, focusedContainerColor = NetflixGray, unfocusedContainerColor = NetflixGray),
            shape = RoundedCornerShape(12.dp), singleLine = true
        )
        Spacer(Modifier.height(12.dp))
        Text(if (query.isBlank()) "Popular Searches" else if (display.isEmpty()) "No results for \"$query\"" else "${display.size} results", color = if (query.isBlank()) NetflixWhite else NetflixLight.copy(0.55f), fontWeight = if (query.isBlank()) FontWeight.Bold else FontWeight.Normal, fontSize = if (query.isBlank()) 15.sp else 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        LazyVerticalGrid(GridCells.Fixed(3), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(display, key = { it.id }) { movie ->
                Box(Modifier.aspectRatio(0.68f).clip(RoundedCornerShape(6.dp)).clickable { onClick(movie) }) {
                    Image(rememberAsyncImagePainter(posterUrl(movie.poster_path)), movie.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(Modifier.fillMaxWidth().align(Alignment.BottomStart).background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.9f)))).padding(5.dp)) { Text(movie.title, color = NetflixWhite, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 13.sp) }
                    if (movie.vote_average > 0) Row(Modifier.align(Alignment.TopEnd).padding(4.dp).clip(RoundedCornerShape(3.dp)).background(Color.Black.copy(0.75f)).padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Star, null, tint = Gold, modifier = Modifier.size(9.dp)); Text("%.1f".format(movie.vote_average), color = NetflixWhite, fontSize = 8.sp) }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(myList: List<Movie>, pad: PaddingValues, onClick: (Movie) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(pad).background(NetflixDark)) {
        item {
            Box(Modifier.fillMaxWidth().height(210.dp).background(Brush.verticalGradient(listOf(Color(0xFF1A0000), NetflixDark)))) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(84.dp).clip(CircleShape).background(Brush.linearGradient(listOf(NetflixRed, Color(0xFF8B0000)))), Alignment.Center) { Text("U", color = NetflixWhite, fontSize = 36.sp, fontWeight = FontWeight.Black) }
                    Spacer(Modifier.height(10.dp))
                    Text("StreamBox User", color = NetflixWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Premium Member", color = NetflixRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("My List" to myList.size.toString(), "Watched" to "24", "Reviews" to "7").forEach { (l, v) -> Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(v, color = NetflixWhite, fontSize = 22.sp, fontWeight = FontWeight.Black); Text(l, color = NetflixLight.copy(0.55f), fontSize = 11.sp) } }
            }
        }
        if (myList.isNotEmpty()) {
            item { Text("❤️ My List", color = NetflixWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 10.dp)) }
            item { LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(myList, key = { it.id }) { MovieCard(it, onClick) } } }
        } else {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Bookmarks, null, tint = NetflixLight.copy(0.25f), modifier = Modifier.size(52.dp)); Spacer(Modifier.height(12.dp)); Text("Your list is empty", color = NetflixLight.copy(0.45f), fontSize = 15.sp); Text("Tap + on any movie to save it", color = NetflixLight.copy(0.3f), fontSize = 12.sp) } } }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                Text("SETTINGS", color = NetflixLight.copy(0.5f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, modifier = Modifier.padding(bottom = 10.dp))
                listOf(Triple(Icons.Default.Notifications, "Notifications", "Manage alerts"), Triple(Icons.Default.Download, "Downloads", "Offline content"), Triple(Icons.Default.Language, "Language", "English"), Triple(Icons.Default.PrivacyTip, "Privacy", "Data & permissions"), Triple(Icons.Default.Help, "Help & Support", "FAQ, Contact us"), Triple(Icons.Default.Info, "About", "Version 2.0")).forEach { (icon, label, sub) ->
                    Row(Modifier.fillMaxWidth().clickable {}.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(NetflixGray2), Alignment.Center) { Icon(icon, null, tint = NetflixWhite, modifier = Modifier.size(20.dp)) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) { Text(label, color = NetflixWhite, fontSize = 15.sp, fontWeight = FontWeight.Medium); Text(sub, color = NetflixLight.copy(0.45f), fontSize = 11.sp) }
                        Icon(Icons.Default.ChevronRight, null, tint = NetflixLight.copy(0.35f))
                    }
                    HorizontalDivider(color = Color(0xFF1C1C1C), thickness = 0.5.dp)
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                OutlinedButton(onClick = {}, Modifier.fillMaxWidth().height(50.dp), border = BorderStroke(1.dp, NetflixRed.copy(0.5f)), shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.outlinedButtonColors(Color.Transparent)) {
                    Icon(Icons.Default.Logout, null, tint = NetflixRed, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Sign Out", color = NetflixRed, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun DetailScreen(movie: Movie, isInMyList: Boolean, onBack: () -> Unit, onToggleMyList: (Movie) -> Unit) {
    val context = LocalContext.current
    var trailerKey by remember { mutableStateOf<String?>(null) }
    var loadingTrailer by remember { mutableStateOf(false) }
    var inMyList by remember { mutableStateOf(isInMyList) }

    LaunchedEffect(movie.id) {
        loadingTrailer = true
        try {
            val vids = RetrofitInstance.api.getVideos(movie.id).results
            trailerKey = vids.firstOrNull { it.site == "YouTube" && it.type == "Trailer" && it.official }?.key
                ?: vids.firstOrNull { it.site == "YouTube" && it.type == "Trailer" }?.key
                ?: vids.firstOrNull { it.site == "YouTube" }?.key
        } catch (_: Exception) { trailerKey = null }
        loadingTrailer = false
    }

    fun openTrailer() {
        val url = if (!trailerKey.isNullOrEmpty()) ytUrl(trailerKey!!) else ytSearch("${movie.title} ${movie.release_date.take(4)} official trailer")
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    BackHandler { onBack() }
    Column(Modifier.fillMaxSize().background(NetflixDark).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(370.dp)) {
            Image(rememberAsyncImagePainter(backdropUrl(movie.backdrop_path).ifEmpty { posterUrl(movie.poster_path) }), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(0.2f), Color.Transparent, Color.Transparent, NetflixDark.copy(0.8f), NetflixDark))))

            // Centered play button overlay
            Box(Modifier.fillMaxSize().clickable { openTrailer() }, Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(76.dp).clip(CircleShape).background(Color.Black.copy(0.7f)).border(2.dp, if (loadingTrailer) NetflixLight.copy(0.4f) else NetflixRed, CircleShape), Alignment.Center) {
                        if (loadingTrailer) CircularProgressIndicator(color = NetflixWhite, modifier = Modifier.size(30.dp), strokeWidth = 2.5.dp)
                        else Icon(Icons.Default.PlayArrow, null, tint = NetflixWhite, modifier = Modifier.size(38.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.clip(RoundedCornerShape(6.dp)).background(NetflixRed).padding(horizontal = 12.dp, vertical = 5.dp)) {
                        Text(if (loadingTrailer) "Loading..." else "▶ Watch on YouTube", color = NetflixWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Back + share
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(0.65f))) { Icon(Icons.Default.ArrowBack, "Back", tint = NetflixWhite) }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "Watch ${movie.title} on StreamBox!") }, "Share")) }, modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.Black.copy(0.65f))) { Icon(Icons.Default.Share, null, tint = NetflixWhite) }
            }
        }

        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(movie.title, color = NetflixWhite, fontSize = 24.sp, fontWeight = FontWeight.Black, lineHeight = 30.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (movie.release_date.length >= 4) Text(movie.release_date.take(4), color = NetflixLight.copy(0.65f), fontSize = 13.sp)
                        if (movie.vote_average > 0) Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Star, null, tint = Gold, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(3.dp)); Text("%.1f".format(movie.vote_average), color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold); Text("/10", color = NetflixLight.copy(0.45f), fontSize = 11.sp) }
                    }
                }
                Image(rememberAsyncImagePainter(posterUrl(movie.poster_path)), null, Modifier.width(68.dp).height(98.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
            }
            if (movie.genre_ids.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { movie.genre_ids.take(3).forEach { gid -> GENRES[gid]?.let { Box(Modifier.clip(RoundedCornerShape(16.dp)).background(NetflixGray2).padding(horizontal = 10.dp, vertical = 4.dp)) { Text(it, color = NetflixLight, fontSize = 11.sp) } } } }
            }
            Spacer(Modifier.height(18.dp))
            // Primary: Play Trailer on YouTube
            Button(onClick = { openTrailer() }, Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(NetflixRed), shape = RoundedCornerShape(10.dp), elevation = ButtonDefaults.buttonElevation(8.dp)) {
                Icon(Icons.Default.PlayArrow, null, tint = NetflixWhite, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (loadingTrailer) "Loading trailer..." else "▶  Play Trailer on YouTube", color = NetflixWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { inMyList = !inMyList; onToggleMyList(movie) }, Modifier.weight(1f).height(50.dp), border = BorderStroke(1.5.dp, if (inMyList) NetflixRed else NetflixLight.copy(0.3f)), shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.outlinedButtonColors(if (inMyList) NetflixRed.copy(0.1f) else Color.Transparent)) {
                    Icon(if (inMyList) Icons.Default.Check else Icons.Default.Add, null, tint = if (inMyList) NetflixRed else NetflixWhite, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text(if (inMyList) "In My List" else "My List", color = if (inMyList) NetflixRed else NetflixWhite, fontSize = 14.sp)
                }
                OutlinedButton(onClick = {}, Modifier.weight(1f).height(50.dp), border = BorderStroke(1.5.dp, NetflixLight.copy(0.3f)), shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.outlinedButtonColors(Color.Transparent)) {
                    Icon(Icons.Default.ThumbUp, null, tint = NetflixWhite, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Rate This", color = NetflixWhite, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            HorizontalDivider(color = Color(0xFF1E1E1E))
            Spacer(Modifier.height(16.dp))
            Text("Overview", color = NetflixWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(movie.overview.ifEmpty { "No overview available." }, color = NetflixLight.copy(if (movie.overview.isEmpty()) 0.4f else 0.82f), fontSize = 14.sp, lineHeight = 22.sp)
            Spacer(Modifier.height(24.dp))
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(NetflixGray), shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color.White.copy(0.05f))) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MovieFilter, null, tint = NetflixRed, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text("More like this", color = NetflixWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold); Text("Browse similar titles", color = NetflixLight.copy(0.45f), fontSize = 12.sp) }
                    Icon(Icons.Default.ChevronRight, null, tint = NetflixLight.copy(0.4f))
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}
