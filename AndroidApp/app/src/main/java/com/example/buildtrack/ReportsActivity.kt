package com.example.buildtrack

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.widget.LinearLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.roundToInt

/** Readable multi-page PDF with report and optional device-local photo pages. */
class ReportsActivity:AppCompatActivity(){
    private var projectId="";private var reportText="";private var reportUid="";private var photos=emptyList<SitePhoto>()
    private lateinit var items:LinearLayout
    private val savePdf=registerForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){uri->
        if(uri==null||reportText.isBlank()||UiKit.uid!=reportUid)return@registerForActivityResult
        try{val pdf=PdfDocument();try{
            val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{textSize=11f;color=Color.rgb(37,39,43)}
            val heading=Paint(Paint.ANTI_ALIAS_FLAG).apply{textSize=19f;color=Color.rgb(215,84,0);isFakeBoldText=true}
            var pageNo=0
            fun page():PdfDocument.Page{val p=pdf.startPage(PdfDocument.PageInfo.Builder(595,842,++pageNo).create());p.canvas.drawText("BUILDTRACK  /  PROJECT INTELLIGENCE",30f,35f,heading);p.canvas.drawText("Page $pageNo",505f,815f,paint);return p}
            val wrapped=reportText.lines().flatMap{line->if(line.isEmpty())listOf("")else buildList<String>{var remaining=line;while(remaining.isNotEmpty()){val n=paint.breakText(remaining,true,535f,null).coerceAtLeast(1);val space=if(n<remaining.length)remaining.take(n).lastIndexOf(' ') else -1;val end=if(space>0)space else n;add(remaining.take(end));remaining=remaining.drop(end).trimStart()}}}
            wrapped.chunked(43).forEach{lines->val p=page();var y=64f;lines.forEach{p.canvas.drawText(it,30f,y,paint);y+=17f};pdf.finishPage(p)}
            photos.take(12).forEach{photo->val file=SitePhotoStore.file(this,reportUid,projectId,photo);val bitmap=BitmapFactory.decodeFile(file.absolutePath,BitmapFactory.Options().apply{inSampleSize=2})?:return@forEach
                val p=page();p.canvas.drawText("SITE PHOTO  •  ${photo.stage}",30f,68f,heading);p.canvas.drawText(java.text.SimpleDateFormat("dd MMM yyyy",java.util.Locale.US).format(java.util.Date(photo.createdAt)),30f,90f,paint)
                val scale=minOf(535f/bitmap.width,570f/bitmap.height);val w=bitmap.width*scale;val h=bitmap.height*scale;p.canvas.drawBitmap(bitmap,null,RectF(30f,110f,30f+w,110f+h),paint)
                var y=125f+h;var left=photo.caption;while(left.isNotEmpty()&&y<795){val n=paint.breakText(left,true,535f,null).coerceAtLeast(1);p.canvas.drawText(left.take(n),30f,y,paint);left=left.drop(n);y+=16f};pdf.finishPage(p);bitmap.recycle()
            }
            contentResolver.openOutputStream(uri)?.use{pdf.writeTo(it)}?:error("Could not open destination")
        }finally{pdf.close()};UiKit.toast(this,"PDF report saved") }catch(e:Exception){UiKit.toast(this,"Export failed: ${e.localizedMessage}")}
    }
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);projectId=UiKit.projectId(this);val root=UiKit.root(this,"Intelligent Project Report")
        root.addView(UiKit.button(this,"Refresh report"){load()});root.addView(UiKit.button(this,"Export report PDF"){if(reportText.isNotBlank())savePdf.launch("BuildTrack_Project_Intelligence.pdf")else UiKit.toast(this,"Load report first")})
        root.addView(UiKit.button(this,"Share text summary"){if(reportText.isNotBlank())startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,reportText)},"Share BuildTrack report"))})
        items=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(items);root.addView(UiKit.button(this,"Back"){finish()})
    }
    override fun onResume(){super.onResume();load()}
    private fun load(){reportText="";photos=emptyList();items.removeAllViews();items.addView(UiKit.label(this,"Preparing report…"))
        if(projectId.isBlank()){items.removeAllViews();items.addView(UiKit.label(this,"Select a project first"));return}
        ProjectInsights.load(projectId,success@{result->val p=result.firstOrNull()?:return@success;reportUid=UiKit.uid.orEmpty();photos=SitePhotoStore.list(this,reportUid,p.id)
            reportText=buildString{
                appendLine("Project: ${p.name} | ${p.status}");appendLine("Generated: ${UiKit.today()}");appendLine("Location: ${p.project.getString("location")}")
                appendLine("--- HEALTH AND SCHEDULE ---");appendLine("Health: ${p.health?.let{"$it/100"}?:"Insufficient data"}");appendLine("Budget / Schedule / Materials / Attendance: ${p.budgetScore?:"N/A"} / ${p.scheduleScore?:"N/A"} / ${p.materialScore?:"N/A"} / ${p.attendanceScore?:"N/A"}")
                appendLine("Actual ${p.completion}% vs planned ${p.expected?.roundToInt()?.let{"$it%"}?:"N/A"}");appendLine("Start: ${p.project.getString("startDate")} | End: ${p.project.getString("endDate")}")
                appendLine("--- BUDGET ---");appendLine("Approved: ${UiKit.money(p.budget)}");appendLine("Spent: ${UiKit.money(p.spent)}");appendLine("Remaining: ${UiKit.money(p.budget-p.spent)}");appendLine("Estimated final cost: ${p.finalCost?.let{UiKit.money(it.toLong())}?:"N/A"}")
                p.finalCost?.let{appendLine("Potential overrun: ${UiKit.money((it-p.budget).coerceAtLeast(0.0).toLong())}")}
                p.expenses.groupBy{it.getString("category")?:"Other"}.forEach{(category,docs)->appendLine("$category: ${UiKit.money(docs.sumOf{it.getLong("amount")?:0L})}")}
                appendLine("--- MATERIAL FORECASTS ---");p.risks.forEach{appendLine(it.name);appendLine(it.summary())};if(p.risks.isEmpty())appendLine("No materials recorded")
                appendLine("--- WORKFORCE ---");appendLine("Workers: ${p.workers.size} | Marked today: ${p.marked}");appendLine("Attendance: ${p.attendanceScore?.let{"$it%"}?:"N/A"}");appendLine("Tasks completed: ${p.tasks.count{it.getString("status")=="Done"}} of ${p.tasks.size}")
                appendLine("--- MILESTONES ---");appendLine("Weighted completion: ${p.milestonePercent?.let{"$it%"}?:"N/A"}");p.milestones.sortedBy{it.getString("plannedDate")}.forEach{appendLine("${it.getString("title")} | ${it.getString("status")} | planned ${it.getString("plannedDate")} | actual ${it.getString("actualDate").orEmpty().ifBlank{"N/A"}}")}
                appendLine("--- RECOMMENDATIONS ---");p.alerts().forEach{appendLine("${it.level}: ${it.title}");appendLine(it.detail)};if(p.alerts().isEmpty())appendLine("No current rule-based alerts")
                appendLine("Local site photos: ${photos.size}; up to 12 newest available images included in PDF.");appendLine("Estimates assume proportional costs, linear schedule, and constant material usage. Health is a heuristic (30/30/25/15 weights renormalized for missing data), not a certified risk assessment. Local photos are not synced.")
            }
            items.removeAllViews();val c=UiKit.card(this);reportText.lines().forEach{line->c.addView(UiKit.label(this,line,if(line.startsWith("---"))17 else 14,line.startsWith("---")))};items.addView(c)
        },{error->items.removeAllViews();items.addView(UiKit.label(this,"Report unavailable: $error"))})
    }
}
