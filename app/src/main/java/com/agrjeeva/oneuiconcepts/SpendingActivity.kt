package com.agrjeeva.oneuiconcepts

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.content.Intent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SpendingActivity : Activity() {
    companion object { const val EXTRA_OPEN_ADD_EXPENSE = "open_add_expense" }
    private val prefs by lazy { getSharedPreferences("widget_spending", MODE_PRIVATE) }
    private val categories = listOf("Food", "Travel", "Shopping", "Bills", "Other")
    private val dark get() = (resources.configuration.uiMode and 0x30) == 0x20
    private val bg get() = if (dark) Color.rgb(12,15,24) else Color.rgb(244,246,251)
    private val cardBg get() = if (dark) Color.rgb(27,32,46) else Color.WHITE
    private val fg get() = if (dark) Color.rgb(246,247,251) else Color.rgb(27,31,42)
    private val muted get() = if (dark) Color.rgb(170,180,198) else Color.rgb(105,113,128)
    private val accent = Color.rgb(36,151,116)
    private var categoryFilter = "All"
    private var sortMode = "Newest first"
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); render(); if (intent.getBooleanExtra(EXTRA_OPEN_ADD_EXPENSE, false)) { intent.removeExtra(EXTRA_OPEN_ADD_EXPENSE); window.decorView.post { addExpense() } } }
    private fun transactions(): JSONArray = try { JSONArray(prefs.getString("transactions", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
    private fun budget(): Long = prefs.getString("budget", "30000")?.toLongOrNull() ?: 30000L
    private fun total(): Long { var sum=0L; val a=transactions(); for(i in 0 until a.length()) sum += a.optJSONObject(i)?.optLong("amount",0) ?: 0; return sum }
    private fun money(v: Long) = "₹" + NumberFormat.getNumberInstance(Locale("en","IN")).format(v)
    private fun panel(): LinearLayout = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(18),dp(17),dp(18),dp(17)); background=rounded(cardBg,22) }
    private fun text(s:String,size:Float,color:Int,bold:Boolean=false)=TextView(this).apply { text=s; textSize=size; setTextColor(color); if(bold) setTypeface(typeface,android.graphics.Typeface.BOLD) }
    private fun space(h:Int)=android.view.View(this).apply { layoutParams=LinearLayout.LayoutParams(1,dp(h)) }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun rounded(color:Int,r:Int)=GradientDrawable().apply { setColor(color); cornerRadius=dp(r).toFloat() }
    private fun button(s:String, action:()->Unit)=TextView(this).apply { text=s; textSize=15f; setTextColor(Color.WHITE); gravity=Gravity.CENTER; setPadding(dp(15),dp(14),dp(15),dp(14)); background=rounded(accent,16); setOnClickListener{action()} }

    private fun render() {
        val scroll=ScrollView(this).apply { setBackgroundColor(bg); isFillViewport=true }
        val page=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(20),dp(22),dp(20),dp(24)) }
        page.addView(text("PERSONAL FINANCE",11f,accent,true)); page.addView(text("Spending",28f,fg,true)); page.addView(text("Your monthly money overview",14f,muted)); page.addView(space(18))
        val all=transactions()
        val monthStart=java.time.LocalDate.now().withDayOfMonth(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val monthEnd=java.time.LocalDate.now().plusMonths(1).withDayOfMonth(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val monthly=mutableListOf<JSONObject>()
        for(i in 0 until all.length()) all.optJSONObject(i)?.let { o ->
            val stamp=o.optLong("timestamp",0L)
            if(stamp==0L || (stamp>=monthStart && stamp<monthEnd)) monthly.add(o)
        }
        val spent=monthly.sumOf { it.optLong("amount",0L) }
        val limit=budget(); val remaining=(limit-spent).coerceAtLeast(0); val pct=if(limit>0) ((spent*100)/limit).toInt().coerceAtMost(100) else 0
        val categoryTotals=categories.associateWith { cat -> monthly.filter { it.optString("category")==cat }.sumOf { it.optLong("amount",0L) } }
        val topCategory=categoryTotals.maxByOrNull { it.value }?.takeIf { it.value>0L }
        val summary=panel()
        summary.addView(text("TOTAL SPENT THIS MONTH",11f,muted,true)); summary.addView(space(5)); summary.addView(text(money(spent),30f,fg,true)); summary.addView(space(8))
        summary.addView(text("$pct% of ${money(limit)} budget used",13f,muted))
        val bar=android.widget.ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply { max=100; progress=pct; progressTintList=android.content.res.ColorStateList.valueOf(accent); progressBackgroundTintList=android.content.res.ColorStateList.valueOf(if(dark) Color.rgb(55,64,78) else Color.rgb(225,232,235)) }
        summary.addView(bar,LinearLayout.LayoutParams(-1,dp(8)).apply { topMargin=dp(10) })
        summary.addView(space(12))
        val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        val left=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; addView(text("REMAINING",10f,muted,true)); addView(text(money(remaining),19f,if(spent>limit) Color.rgb(235,115,100) else accent,true)) }
        val right=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.END; addView(text("MONTHLY BUDGET",10f,muted,true)); addView(text(money(limit),19f,fg,true)) }
        row.addView(left,LinearLayout.LayoutParams(0,-2,1f)); row.addView(right,LinearLayout.LayoutParams(0,-2,1f)); summary.addView(row); page.addView(summary); page.addView(space(14))
        page.addView(button("+  Add an expense") { addExpense() }); page.addView(space(10))
        val budgetBtn=TextView(this).apply { text="Edit monthly budget"; textSize=14f; setTextColor(accent); setPadding(dp(4),dp(10),dp(4),dp(10)); setOnClickListener{editBudget()} }; page.addView(budgetBtn); page.addView(space(8))
        val breakdown=panel(); breakdown.addView(text("CATEGORY BREAKDOWN",11f,muted,true)); breakdown.addView(space(8))
        val a=JSONArray().apply { monthly.forEach { put(it) } }
        categories.forEach { cat -> val amount=categoryTotals[cat] ?: 0L
            val line=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
            line.addView(text(cat,14f,fg,true),LinearLayout.LayoutParams(0,-2,1f)); line.addView(text(money(amount),14f,fg,true)); breakdown.addView(line); breakdown.addView(space(7))
        }
        page.addView(breakdown); page.addView(space(14))
        val recent=panel(); recent.addView(text("TRANSACTIONS",11f,muted,true)); recent.addView(space(8))
        val controls=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        controls.addView(button("Filter · " + categoryFilter) { chooseFilter() },LinearLayout.LayoutParams(0,-2,1f).apply { rightMargin=dp(6) })
        controls.addView(button("Sort · " + sortMode) { chooseSort() },LinearLayout.LayoutParams(0,-2,1f).apply { leftMargin=dp(6) })
        recent.addView(controls); recent.addView(space(10))
        val visible=monthly.mapIndexed { index,o -> index to o }.filter { categoryFilter=="All" || it.second.optString("category","Other")==categoryFilter }.let { list ->
            when(sortMode) { "Highest amount" -> list.sortedByDescending { it.second.optLong("amount",0L) }; "Lowest amount" -> list.sortedBy { it.second.optLong("amount",0L) }; "Oldest first" -> list.sortedBy { it.second.optLong("timestamp",0L) }; else -> list.sortedByDescending { it.second.optLong("timestamp",0L) } }
        }
        if(visible.isEmpty()) recent.addView(text("No matching expenses. Change the filter or add an expense.",14f,muted))
        else visible.forEach { (index,o) ->
            val sourceIndex=(0 until all.length()).firstOrNull { all.optJSONObject(it) === o } ?: index
            val line=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; setPadding(0,dp(5),0,dp(5)) }
            val words=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
            words.addView(text(o.optString("category","Other"),14f,fg,true))
            val note=o.optString("note","")
            words.addView(text(if(note.isBlank()) o.optString("date","") else note+" · "+o.optString("date",""),11f,muted))
            line.addView(words,LinearLayout.LayoutParams(0,-2,1f)); line.addView(text(money(o.optLong("amount",0L)),14f,fg,true))
            line.setOnClickListener { editExpense(sourceIndex) }
            line.setOnLongClickListener { confirmDelete(sourceIndex); true }
            recent.addView(line); recent.addView(space(4))
        }
        recent.addView(text("Tap a transaction to edit · Long-press to delete",11f,muted))
        page.addView(recent); page.addView(space(14)); page.addView(text("Stored on this device only · No bank connection",12f,muted))
        scroll.addView(page); setContentView(scroll)
    }
    private fun addExpense() = showExpenseEditor(-1)
    private fun editExpense(index:Int) = showExpenseEditor(index)
    private fun showExpenseEditor(index:Int) {
        val arr=transactions()
        val existing=if(index in 0 until arr.length()) arr.optJSONObject(index) else null
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(20),dp(8),dp(20),0) }
        val amount=EditText(this).apply { hint="Amount in rupees"; inputType=android.text.InputType.TYPE_CLASS_NUMBER; if(existing!=null)setText(existing.optLong("amount",0).toString()) }
        val note=EditText(this).apply { hint="Note"; if(existing!=null)setText(existing.optString("note","")) }
        val date=EditText(this).apply { hint="Date (e.g. 5 Jan)"; setText(existing?.optString("date") ?: SimpleDateFormat("d MMM",Locale.getDefault()).format(Date())) }
        box.addView(amount); box.addView(note); box.addView(date)
        var selected=categories.indexOf(existing?.optString("category")).let { if(it<0) 0 else it }
        AlertDialog.Builder(this).setTitle(if(existing==null) "Add expense" else "Edit expense").setView(box)
            .setSingleChoiceItems(categories.toTypedArray(),selected) { _,which -> selected=which }
            .setPositiveButton("Save") { _,_ ->
                val value=amount.text.toString().toLongOrNull()
                if(value==null||value<=0) { Toast.makeText(this,"Enter a valid amount",Toast.LENGTH_SHORT).show(); return@setPositiveButton }
                val dateText=date.text.toString().trim()
                val stamp=try { SimpleDateFormat("d MMM",Locale.getDefault()).parse(dateText)?.time ?: System.currentTimeMillis() } catch(_:Exception) { System.currentTimeMillis() }
                val item=JSONObject().put("amount",value).put("category",categories[selected]).put("note",note.text.toString().trim()).put("date",dateText).put("timestamp",stamp)
                if(existing==null) arr.put(item) else arr.put(index,item)
                prefs.edit().putString("transactions",arr.toString()).apply(); refreshWidget(); render()
            }.setNegativeButton("Cancel",null).show()
    }
    private fun chooseFilter() {
        val options=(listOf("All")+categories).toTypedArray()
        AlertDialog.Builder(this).setTitle("Filter category").setSingleChoiceItems(options,options.indexOf(categoryFilter)) { dialog,which ->
            categoryFilter=options[which]; dialog.dismiss(); render()
        }.setNegativeButton("Cancel",null).show()
    }
    private fun chooseSort() {
        val options=arrayOf("Newest first","Oldest first","Highest amount","Lowest amount")
        AlertDialog.Builder(this).setTitle("Sort transactions").setSingleChoiceItems(options,options.indexOf(sortMode)) { dialog,which ->
            sortMode=options[which]; dialog.dismiss(); render()
        }.setNegativeButton("Cancel",null).show()
    }
    private fun confirmDelete(index:Int) {
        AlertDialog.Builder(this).setTitle("Delete expense?").setMessage("This transaction will be removed from this device.")
            .setNegativeButton("Cancel",null).setPositiveButton("Delete") { _,_ ->
                val arr=transactions(); if(index in 0 until arr.length()) {
                    val next=JSONArray(); for(i in 0 until arr.length()) if(i!=index) next.put(arr.opt(i))
                    prefs.edit().putString("transactions",next.toString()).apply(); refreshWidget(); render()
                }
            }.show()
    }
    private fun editBudget() {
        val field=EditText(this).apply{inputType=android.text.InputType.TYPE_CLASS_NUMBER;setText(budget().toString());hint="Monthly budget in rupees"}
        AlertDialog.Builder(this).setTitle("Monthly budget").setView(field).setPositiveButton("Save"){_,_->val v=field.text.toString().toLongOrNull();if(v!=null&&v>0){prefs.edit().putString("budget",v.toString()).apply();refreshWidget();render()}else Toast.makeText(this,"Enter a valid budget",Toast.LENGTH_SHORT).show()}.setNegativeButton("Cancel",null).show()
    }
    private fun refreshWidget(){val manager=AppWidgetManager.getInstance(this);val ids=manager.getAppWidgetIds(ComponentName(this,SpendingWidgetReceiver::class.java));if(ids.isNotEmpty())sendBroadcast(Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setComponent(ComponentName(this,SpendingWidgetReceiver::class.java)).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,ids))}
}