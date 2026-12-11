package dev.PLACEHOLDER.app

/** A private, short-lived process relaunches the app after its old process exits. */
class PreferencesRestartActivity : android.app.Activity() {
    override fun onCreate(state: android.os.Bundle?) {
        super.onCreate(state)
        window.setBackgroundDrawableResource(android.R.color.black)
        val logo = android.widget.ImageView(this).apply { setImageResource(R.drawable.wetube_logo) }
        val frame = android.widget.FrameLayout(this).apply {
            addView(logo, android.widget.FrameLayout.LayoutParams((160 * resources.displayMetrics.density).toInt(),
                (160 * resources.displayMetrics.density).toInt(), android.view.Gravity.CENTER))
        }
        setContentView(frame)
        val previous = intent.getIntExtra("previousPid", -1)
        val manager = getSystemService(android.app.ActivityManager::class.java)
        if (manager.runningAppProcesses.orEmpty().any { it.pid == previous && it.uid == android.os.Process.myUid() && it.processName == packageName })
            android.os.Process.killProcess(previous)
        android.os.Handler(mainLooper).postDelayed({
            startActivity(android.content.Intent(this, MainActivity::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK))
            finish()
            android.os.Handler(mainLooper).postDelayed({ android.os.Process.killProcess(android.os.Process.myPid()) }, 1_000)
        }, 350)
    }
}
