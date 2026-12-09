
package com.example.buildtrack

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)
        PremiumUi.decorate(this)

        val btnOpenRegister =
            findViewById<Button>(R.id.btnOpenRegister)

        btnOpenRegister.setOnClickListener {

            val intent = Intent(
                this,
                RegisterActivity::class.java
            )

            startActivity(intent)
        }

        findViewById<Button>(R.id.btnJoinTeam).setOnClickListener {
            startActivity(Intent(this, JoinTeamActivity::class.java))
        }

        findViewById<Button>(R.id.btnOpenLogin)
            .setOnClickListener {
                startActivity(
                    Intent(this, LoginActivity::class.java)
                )
            }
    }
}
