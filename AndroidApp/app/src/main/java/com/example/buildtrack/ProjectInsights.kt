package com.example.buildtrack

import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.QuerySnapshot
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/** One owner-filtered read per collection, shared by health, alerts and reports. */
object ProjectInsights {
    data class Alert(val title:String,val detail:String,val level:String)
    data class MaterialRisk(val name:String,val unit:String,val stock:Long,val minimum:Long,val daily:Long,val lead:Long,val coverage:Long) {
        val point get()=DecisionMath.reorderPoint(daily,lead,minimum)
        val days get()=DecisionMath.daysToThreshold(stock,daily,minimum.toDouble())
        val orderDays get()=DecisionMath.daysToThreshold(stock,daily,point)
        val exhausted get()=DecisionMath.daysToThreshold(stock,daily,0.0)
        val purchase get()=DecisionMath.orderQuantity(stock,daily,lead,minimum,coverage)
        val orderNow get()=daily>0 && stock<=point
        fun summary()="Stock $stock $unit • daily $daily • minimum $minimum • delivery ${lead}d\nMinimum: ${days?.let { "$it days" }?:"No forecast"} | Reorder: ${orderDays?.let { "$it days" }?:"No forecast"}\nStock exhausted: ${exhausted?.let { "$it days" }?:"No forecast"}\nReorder point ${point.toLong()} $unit • suggested order $purchase $unit"
    }
    data class Snapshot(val project:DocumentSnapshot,val expenses:List<DocumentSnapshot>,val materials:List<DocumentSnapshot>,val workers:List<DocumentSnapshot>,val attendance:List<DocumentSnapshot>,val tasks:List<DocumentSnapshot>,val milestones:List<DocumentSnapshot>) {
        val id get()=project.id
        val name get()=project.getString("name")?:"Project"
        val status get()=project.getString("status")?:"Planned"
        val budget get()=project.getLong("budget")?:0L
        val completion get()=(project.getLong("completionPercent")?:0L).coerceIn(0,100).toInt()
        val spent get()=expenses.sumOf{it.getLong("amount")?:0L}
        val finalCost get()=DecisionMath.finalCost(spent,completion)
        val expected get()=day(project.getString("startDate"))?.let { start -> day(project.getString("endDate"))?.let { end -> day(UiKit.today())?.let { now -> DecisionMath.expectedProgress(now-start,end-start) } } }
        val daysLeft get()=day(project.getString("endDate"))?.let{end->day(UiKit.today())?.let{end-it}}
        val risks get()=materials.map { m-> MaterialRisk(m.getString("name")?:"Material",m.getString("unit")?:"units",m.getLong("quantity")?:0,m.getLong("minimumStock")?:0,m.getLong("dailyUsage")?:0,m.getLong("leadTimeDays")?:3,m.getLong("coverageDays")?:7) }
        val todayMarks get()=attendance.filter{it.getString("date")==UiKit.today()}.associateBy{it.getString("workerId")}
        val marked get()=workers.count{todayMarks[it.id]!=null}
        val attendanceScore get()=if(marked==0 || marked<workers.size) null else (workers.sumOf{when(todayMarks[it.id]?.getString("status")){"Present"->1.0;"Half Day"->0.5;else->0.0}}/marked*100).roundToInt()
        val budgetScore get()=DecisionMath.budgetHealth(budget,spent,completion)
        val scheduleScore get()=DecisionMath.scheduleHealth(completion,expected)
        val materialScore get()=if(risks.isEmpty()) null else (100.0*risks.count{it.stock>it.minimum && !it.orderNow}/risks.size).roundToInt()
        val health get()=DecisionMath.health(budgetScore,scheduleScore,materialScore,attendanceScore)
        val milestonePercent get()=DecisionMath.milestoneProgress(milestones.map{(it.getLong("weight")?:0L) to (it.getString("status")=="Completed")})
        fun alerts():List<Alert> = buildList {
            if(status=="Archived" || status=="Completed") return@buildList
            if(budget>0 && spent>budget) add(Alert("Budget exceeded","Spent ${UiKit.money(spent)} of ${UiKit.money(budget)}","Critical"))
            else if(budget>0 && finalCost?.let{it>budget}==true) add(Alert("Budget overrun predicted","Estimated ${UiKit.money(finalCost!!.toLong())}; review remaining costs.","Warning"))
            else if(budget>0 && spent.toDouble()/budget>=.8) add(Alert("Budget approaching limit","Review spending before committing more funds.","Warning"))
            risks.forEach{r-> when {
                r.stock==0L -> add(Alert("Out of stock: ${r.name}","Restock immediately. ${r.summary()}","Critical"))
                r.stock<=r.minimum -> add(Alert("Low stock: ${r.name}",r.summary(),"Critical"))
                r.orderNow -> add(Alert("Reorder now: ${r.name}",r.summary(),"Warning"))
                r.orderDays?.let{it in 1..3}==true -> add(Alert("Upcoming reorder: ${r.name}",r.summary(),"Warning"))
            }}
            daysLeft?.let { if(completion<100 && it<=7) add(Alert(if(it<0) "Project overdue" else "Handover approaching",if(it<0) "${-it} days past deadline" else "$it days remaining","Warning")) }
            if(expected?.let{it-completion>=10}==true) add(Alert("Behind planned progress","Actual $completion% vs planned ${expected!!.roundToInt()}% (linear schedule).","Warning"))
            attendanceScore?.let{if(it<80) add(Alert("Attendance below target","Today's equivalent attendance: $it%","Warning"))}
            if(workers.isNotEmpty() && marked<workers.size) add(Alert("Attendance incomplete","$marked of ${workers.size} workers marked today.","Info"))
            tasks.filter{it.getString("status")!="Done" && (it.getString("dueDate")?:"9999")<UiKit.today()}.forEach{add(Alert("Overdue task: ${it.getString("title")}","Due ${it.getString("dueDate")}","Warning"))}
            milestones.forEach{m->if(m.getString("status")=="Completed") add(Alert("Milestone completed: ${m.getString("title")}","Actual date ${m.getString("actualDate")}","Info")) else if((m.getString("plannedDate")?:"9999")<UiKit.today()) add(Alert("Milestone overdue: ${m.getString("title")}","Planned ${m.getString("plannedDate")}","Warning"))}
        }
    }
    private fun day(value:String?):Long?=try{SimpleDateFormat("yyyy-MM-dd",Locale.US).apply{isLenient=false;timeZone=TimeZone.getTimeZone("UTC")}.parse(value?:"")?.time?.div(86400000)}catch(_:Exception){null}
    fun load(projectId:String?, success:(List<Snapshot>)->Unit, failure:(String)->Unit){
        val uid=UiKit.uid ?: run{failure("Sign in first");return}
        val collections=listOf("projects","expenses","materials","workers","attendance","tasks","milestones")
        val reads=collections.map{UiKit.db.collection(it).whereEqualTo("contractorId",uid).get()}
        Tasks.whenAllSuccess<QuerySnapshot>(reads).addOnSuccessListener{results->
            if(UiKit.uid!=uid){failure("Account changed");return@addOnSuccessListener}
            val groups=results.drop(1).map{r->r.documents.groupBy{it.getString("projectId")}}
            val projects=results[0].documents.filter{projectId==null || it.id==projectId}
            if(projectId!=null && projects.isEmpty()){failure("Project not accessible");return@addOnSuccessListener}
            success(projects.map{p->val g=groups.map{it[p.id].orEmpty()};Snapshot(p,g[0],g[1],g[2],g[3],g[4],g[5])})
        }.addOnFailureListener{failure(it.localizedMessage?:"Unable to load project data")}
    }
}
