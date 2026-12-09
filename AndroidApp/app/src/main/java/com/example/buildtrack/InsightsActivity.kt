package com.example.buildtrack

import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.roundToInt

class InsightsActivity:AppCompatActivity(){
    private lateinit var items:LinearLayout
    private var projectId=""
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        projectId=UiKit.projectId(this)
        val root=UiKit.root(this,"Project Intelligence")
        root.addView(UiKit.label(this,"DECISION SUPPORT  •  Explainable planning estimates",13,true))
        root.addView(UiKit.button(this,"Refresh analysis"){load()})
        items=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(items)
        root.addView(UiKit.button(this,"Back"){finish()})
    }
    override fun onResume(){super.onResume();load()}
    private fun load(){
        items.removeAllViews();items.addView(UiKit.label(this,"Reading project records…"))
        ProjectInsights.load(projectId.takeIf{it.isNotBlank()}, success@{ results->
            if(isFinishing||isDestroyed)return@success
            items.removeAllViews()
            results.filter{projectId.isNotBlank()||it.status!="Archived"}.forEach{p->
                val card=UiKit.card(this)
                card.addView(UiKit.label(this,p.name,22,true))
                val score=p.health
                card.addView(UiKit.label(this,score?.let{"$it / 100  •  ${if(it>=80) "Healthy" else if(it>=50) "Needs attention" else "At risk"}"}?:"Insufficient data",30,true))
                listOf("Budget (30%)" to p.budgetScore,"Schedule (30%)" to p.scheduleScore,"Materials (25%)" to p.materialScore,"Attendance (15%)" to p.attendanceScore).forEach{(label,value)->
                    card.addView(UiKit.label(this,"$label   ${value?.let{"$it%"}?:"Not enough data"}",14,true))
                    if(value!=null)card.addView(ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{max=100;progress=value;progressTintList=android.content.res.ColorStateList.valueOf(PremiumUi.orange)})
                }
                card.addView(UiKit.label(this,"Missing indicators are excluded and weights renormalized. Schedule assumes linear progress; attendance uses today's fully marked roster (half day = 0.5). Materials score is the proportion above minimum and not at reorder point. Heuristic, not a certified risk rating.",12))
                items.addView(card)
                val budget=UiKit.card(this);budget.addView(UiKit.label(this,"Budget forecast",20,true))
                budget.addView(UiKit.label(this,"Approved: ${UiKit.money(p.budget)}\nSpent: ${UiKit.money(p.spent)}\nActual progress: ${p.completion}%\nEstimated final cost: ${p.finalCost?.let{UiKit.money(it.toLong())}?:"Unavailable until spending and progress are recorded"}",15))
                p.finalCost?.let { estimate->budget.addView(UiKit.label(this,if(estimate>p.budget)"Potential overrun: ${UiKit.money((estimate-p.budget).toLong())}" else "Forecast within approved budget",17,true)) }
                budget.addView(DecisionChartView(this, listOf("Budget" to p.budget.toDouble(),"Spent" to p.spent.toDouble()) + listOfNotNull(p.finalCost?.let{"Forecast" to it})).apply{layoutParams=LinearLayout.LayoutParams(-1,UiKit.dp(this@InsightsActivity,165))})
                budget.addView(UiKit.label(this,"Estimate = spending ÷ completion fraction. Assumes proportional costs; not a guarantee.",12));items.addView(budget)
                val schedule=UiKit.card(this);schedule.addView(UiKit.label(this,"Schedule & attendance",20,true))
                schedule.addView(UiKit.label(this,"Planned progress: ${p.expected?.roundToInt()?.let{"$it%"}?:"Unavailable"}\nActual progress: ${p.completion}%\nAttendance marked: ${p.marked}/${p.workers.size}\nAttendance equivalent: ${p.attendanceScore?.let{"$it%"}?:"Unavailable"}",15));p.expected?.let{expected->schedule.addView(DecisionChartView(this,listOf("Planned" to expected,"Actual" to p.completion.toDouble()),"%").apply{layoutParams=LinearLayout.LayoutParams(-1,UiKit.dp(this@InsightsActivity,155))})};items.addView(schedule)
                val inventory=UiKit.card(this);inventory.addView(UiKit.label(this,"Material planning",20,true));if(p.risks.isEmpty())inventory.addView(UiKit.label(this,"Add materials to get forecasts."))
                p.risks.forEach{r->inventory.addView(UiKit.label(this,r.name,16,true));inventory.addView(UiKit.label(this,r.summary(),14))};items.addView(inventory)
                val action=UiKit.card(this);action.addView(UiKit.label(this,"Recommended actions",20,true));val alerts=p.alerts();if(alerts.isEmpty())action.addView(UiKit.label(this,"No current rule-based warnings."));alerts.forEach{a->action.addView(UiKit.label(this,"${a.level.uppercase()} • ${a.title}",15,true));action.addView(UiKit.label(this,a.detail,13))};items.addView(action)
                items.addView(UiKit.button(this,"Open milestone timeline"){UiKit.go(this,MilestonesActivity::class.java,p.id)})
                items.addView(UiKit.button(this,"Export detailed report"){UiKit.go(this,ReportsActivity::class.java,p.id)})
            }
            if(items.childCount==0)items.addView(UiKit.label(this,"Create a project first."))
        },{error->items.removeAllViews();items.addView(UiKit.label(this,"Unable to load: $error"))})
    }
}
