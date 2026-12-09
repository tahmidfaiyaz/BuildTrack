package com.example.buildtrack

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

/** Consistent orange card / input UI for all project-scoped, dynamically built screens. */
object UiKit {
    val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    val uid: String? get() = FirebaseAuth.getInstance().currentUser?.uid
    fun dp(c: Context, d: Int): Int = (d * c.resources.displayMetrics.density).toInt()
    fun money(v: Long): String = "৳" + NumberFormat.getNumberInstance(Locale("en", "IN")).format(v)
    fun today(): String { val c=Calendar.getInstance(); return String.format(Locale.US,"%04d-%02d-%02d",c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH)) }
    fun month(): String = today().substring(0,7)
    fun toast(c: Context, text: String) = Toast.makeText(c,text,Toast.LENGTH_LONG).show()
    fun root(a: AppCompatActivity, title: String): LinearLayout {
        a.setContentView(R.layout.activity_simple_module)
        PremiumUi.setupChrome(a)
        val root = a.findViewById<LinearLayout>(R.id.simpleRoot)
        val hero = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(a,20),dp(a,20),dp(a,20),dp(a,22))
            setBackgroundResource(R.drawable.pr_soft_header)
            val lp=LinearLayout.LayoutParams(-1,-2)
            lp.bottomMargin=dp(a,18)
            layoutParams=lp
        }
        val overline=label(a,"BUILDTRACK  /  WORKSPACE",11,true).apply {
            setTextColor(PremiumUi.orange); letterSpacing=0.10f; setPadding(0,0,0,0)
        }
        val heading=label(a,title,25,true).apply {
            setTextColor(PremiumUi.ink); setPadding(0,dp(a,8),0,0)
        }
        hero.addView(overline);hero.addView(heading)
        root.addView(hero)
        return root
    }
    fun label(c: Context,text: String,size: Int=16,bold: Boolean=false): TextView = TextView(c).apply {
        this.text=text; textSize=size.toFloat(); setTextColor(if(size<=13) PremiumUi.muted else PremiumUi.ink)
        if(bold) setTypeface(null,Typeface.BOLD)
        setPadding(dp(c,2),dp(c,7),dp(c,2),dp(c,7))
    }
    fun button(c: Context,text:String,fn:()->Unit):Button = Button(c).apply {
        this.text=text
        val secondary=listOf("back","cancel","logout","sign out","delete","archive","refresh").any { text.startsWith(it,true) }
        PremiumUi.styleButton(this,secondary)
        layoutParams=LinearLayout.LayoutParams(-1,dp(c,52)).apply { bottomMargin=dp(c,9) }
        setOnClickListener { fn() }
    }
    fun input(c:Context,hint:String, number:Boolean=false):EditText = EditText(c).apply {
        this.hint=hint
        inputType=if(number) InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        isSingleLine=!hint.contains("Notes",true) && !hint.contains("Description",true)
        PremiumUi.styleInput(this)
        layoutParams=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(c,10) }
    }
    fun card(c:Context):LinearLayout = LinearLayout(c).apply {
        orientation=LinearLayout.VERTICAL
        setPadding(dp(c,16),dp(c,13),dp(c,16),dp(c,15))
        setBackgroundResource(R.drawable.pr_paper_card)
        elevation=dp(c,1).toFloat()
        layoutParams=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(c,12) }
    }
    fun drop(c:Context, options:List<String>):Spinner = Spinner(c).apply {
        val adapt=ArrayAdapter(c,android.R.layout.simple_spinner_item,options)
        adapt.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        adapter=adapt
        PremiumUi.styleSpinner(this)
        layoutParams=LinearLayout.LayoutParams(-1,dp(c,52)).apply { bottomMargin=dp(c,10) }
    }
    fun dateButton(a: Activity, first: String=today(), onChange:(String)->Unit):Button {
        var chosen=first
        return Button(a).apply {
            text="Date: $chosen"
            PremiumUi.styleButton(this,true)
            layoutParams=LinearLayout.LayoutParams(-1,dp(a,52)).apply {bottomMargin=dp(a,9)}
            setOnClickListener {
                val c=Calendar.getInstance()
                val nums=chosen.split('-').mapNotNull { it.toIntOrNull() }
                if(nums.size==3) c.set(nums[0],nums[1]-1,nums[2])
                DatePickerDialog(a,{_,y,m,d->
                    chosen=String.format(Locale.US,"%04d-%02d-%02d",y,m+1,d)
                    text="Date: $chosen";onChange(chosen)
                },c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show()
            }
        }
    }
    fun requireProject(a:AppCompatActivity,projectId:String,done:(String)->Unit) {
        val uid=uid
        if(projectId.isBlank()||uid==null){toast(a,"Please log in and select a project");a.finish();return}
        db.collection("projects").document(projectId).get().addOnSuccessListener { doc ->
            if(!doc.exists() || doc.getString("contractorId")!=uid) {toast(a,"Project not found or access denied");a.finish()}
            else done(doc.getString("name")?:"Unnamed Project")
        }.addOnFailureListener { toast(a,"Unable to verify project: ${it.localizedMessage}");a.finish() }
    }
    fun projectId(a:Activity)=a.intent.getStringExtra("projectId").orEmpty()
    fun go(a:Activity,type:Class<*>,projectId:String) {
        a.startActivity(android.content.Intent(a,type).putExtra("projectId",projectId))
    }
    fun refreshButton(a:AppCompatActivity,r:LinearLayout,fn:()->Unit) {r.addView(button(a,"Refresh",fn))}
}
