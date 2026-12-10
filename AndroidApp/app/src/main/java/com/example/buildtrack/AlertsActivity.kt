package com.example.buildtrack

import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

/** Central, live-on-refresh recommendation center. No paid scheduled backend. */
class AlertsActivity:AppCompatActivity(){
    private var projectId="";private lateinit var items:LinearLayout
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        projectId=UiKit.projectId(this);val root=UiKit.root(this,"Notification Center")
        root.addView(UiKit.label(this,"Calculated from current Firestore records on open or refresh. Local stock notifications are separate; no background push service.",13))
        root.addView(UiKit.button(this,"Refresh alerts"){load()})
        items=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(items)
        root.addView(UiKit.button(this,"Back"){finish()})
    }
    override fun onResume(){super.onResume();load()}
    private fun load(){items.removeAllViews();items.addView(UiKit.label(this,"Checking project risks…"))
        ProjectInsights.load(projectId.takeIf{it.isNotBlank()},{results->
            items.removeAllViews();var count=0
            results.forEach{p->p.alerts().forEach{a->count++;val c=UiKit.card(this)
                c.addView(UiKit.label(this,"${a.level.uppercase()}  •  ${p.name}",12,true).apply{setTextColor(if(a.level=="Critical")android.graphics.Color.rgb(180,38,38) else PremiumUi.orange)})
                c.addView(UiKit.label(this,a.title,19,true));c.addView(UiKit.label(this,a.detail,14))
                c.addView(UiKit.button(this,"View project intelligence"){UiKit.go(this,InsightsActivity::class.java,p.id)});items.addView(c)
            }}
            if(count==0)items.addView(UiKit.label(this,"No current alerts for the selected project(s)."))
        },{error->items.removeAllViews();items.addView(UiKit.label(this,"Could not check alerts: $error"))})
    }
}
