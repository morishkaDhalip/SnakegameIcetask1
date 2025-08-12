package com.fake.snakegameicetask1

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

class MainActivity : AppCompatActivity() {
    private lateinit var gameView: GameView
    private lateinit var btnUp: Button
    private lateinit var btnDown: Button
    private lateinit var btnLeft: Button
    private lateinit var btnRight: Button

    private val db = Firebase.firestore
    private val auth = Firebase.auth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Redirect to login if not authenticated
        if (auth.currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        FirebaseApp.initializeApp(this)
        setContentView(R.layout.activity_main)

        gameView = findViewById(R.id.gameView)
        btnUp = findViewById(R.id.btnUp)
        btnDown = findViewById(R.id.btnDown)
        btnLeft = findViewById(R.id.btnLeft)
        btnRight = findViewById(R.id.btnRight)

        gameView.setDirectionButtons(btnUp, btnDown, btnLeft, btnRight)

        gameView.onGameOver = { score ->
            showGameOver(score)
            saveScoreToFirestore(score)
        }
    }

    private fun showGameOver(score: Int) {
        runOnUiThread {
            AlertDialog.Builder(this)
                .setTitle("Game Over")
                .setMessage("Score: $score")
                .setPositiveButton("Restart") { _, _ -> recreate() }
                .setNeutralButton("Leaderboard") { _, _ -> showLeaderboard() }
                .setNegativeButton("Logout") { _, _ -> logout() }
                .setCancelable(false)
                .show()
        }
    }

    private fun logout() {
        auth.signOut()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun saveScoreToFirestore(score: Int) {
        val user = auth.currentUser
        if (user != null) {
            val data = mapOf(
                "uid" to user.uid,
                "user" to (user.email ?: "anonymous"),
                "score" to score,
                "ts" to FieldValue.serverTimestamp()
            )
            db.collection("scores").add(data)
        }
    }

    private fun showLeaderboard() {
        db.collection("scores")
            .orderBy("score", Query.Direction.DESCENDING)
            .limit(10)
            .get()
            .addOnSuccessListener { snap ->
                val sb = StringBuilder()
                for (doc in snap.documents) {
                    sb.append("${doc.getString("user")}: ${doc.getLong("score")}\n")
                }
                AlertDialog.Builder(this)
                    .setTitle("Leaderboard")
                    .setMessage(sb.toString())
                    .setPositiveButton("OK", null)
                    .show()
            }
    }
}
