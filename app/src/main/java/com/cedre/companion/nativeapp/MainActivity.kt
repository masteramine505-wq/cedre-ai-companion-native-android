package com.cedre.companion.nativeapp

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val Navy = Color(0xFF071621)
private val Surface = Color(0xFF102A38)
private val Surface2 = Color(0xFF173746)
private val Border = Color(0xFF285462)
private val Cedar = Color(0xFF21D4AA)
private val Text = Color(0xFFF3FBFA)
private val Muted = Color(0xFF9BB7BD)
private val Amber = Color(0xFFFFC857)
private val Danger = Color(0xFFFF778A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CedreTheme { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { CompanionApp() } } }
    }
}

@Composable private fun CedreTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(primary=Cedar, background=Navy, surface=Surface, onSurface=Text, onBackground=Text, outline=Border, error=Danger),
        typography = Typography(bodyLarge = MaterialTheme.typography.bodyLarge.copy(lineHeight=25.sp)), content = content
    )
}

private enum class Tab(val label: String, val icon: String) {
    HOME("اليوم","⌂"), TASKS("المهام","✓"), IDEAS("الأفكار","✦"), CHECKPOINT("التوقف","⚑"), GITHUB("GitHub","◈"), SETTINGS("الإعدادات","⚙")
}

@Composable private fun CompanionApp() {
    val context = LocalContext.current
    val db = remember { CompanionDatabase(context) }
    var tab by remember { mutableStateOf(Tab.HOME) }
    var tasks by remember { mutableStateOf(db.tasks()) }
    var ideas by remember { mutableStateOf(db.ideas()) }
    var checkpoints by remember { mutableStateOf(db.checkpoints()) }
    val reload = { tasks=db.tasks(); ideas=db.ideas(); checkpoints=db.checkpoints() }
    Scaffold(
        containerColor=Navy,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar={ CedreHeader() },
        bottomBar={
            NavigationBar(
                modifier = Modifier.navigationBarsPadding(),
                containerColor=Surface,
                tonalElevation=0.dp
            ) {
                Tab.entries.forEach { item ->
                    NavigationBarItem(selected=tab==item, onClick={tab=item}, icon={Text(item.icon,fontSize=18.sp)}, label={Text(item.label,fontSize=10.sp)}, colors=NavigationBarItemDefaults.colors(selectedIconColor=Cedar,selectedTextColor=Cedar,indicatorColor=Surface2,unselectedIconColor=Muted,unselectedTextColor=Muted))
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when(tab) {
                Tab.HOME -> HomeScreen(tasks, checkpoints.firstOrNull{it.active}, onClose={tab=Tab.CHECKPOINT}, onTasks={tab=Tab.TASKS})
                Tab.TASKS -> TasksScreen(tasks, db, reload)
                Tab.IDEAS -> IdeasScreen(ideas, db, reload)
                Tab.CHECKPOINT -> CheckpointsScreen(checkpoints, db, reload)
                Tab.GITHUB -> GithubScreen()
                Tab.SETTINGS -> SettingsScreen(db)
            }
        }
    }
}

@Composable private fun CedreHeader() {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Navy)
            .statusBarsPadding()
            .padding(horizontal=18.dp, vertical=12.dp),
        horizontalArrangement=Arrangement.SpaceBetween,
        verticalAlignment=Alignment.CenterVertically
    ) {
        Column(horizontalAlignment=Alignment.End) { Text("CÈDRE Companion",color=Text,fontWeight=FontWeight.Bold,fontSize=20.sp); Text("مركز قيادة يومك",color=Muted,fontSize=12.sp) }
        Box(Modifier.size(42.dp).background(Cedar,RoundedCornerShape(13.dp)),contentAlignment=Alignment.Center){Text("C",color=Navy,fontWeight=FontWeight.Black,fontSize=22.sp)}
    }
}

@Composable private fun Page(title:String, subtitle:String?=null, content:@Composable ColumnScope.()->Unit) {
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { Column { Text(title,color=Text,fontSize=27.sp,fontWeight=FontWeight.ExtraBold); if(subtitle!=null) Text(subtitle,color=Muted,fontSize=13.sp) } }
        item { Column(verticalArrangement=Arrangement.spacedBy(12.dp),content=content) }
    }
}

@Composable private fun Panel(modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit) = Surface(modifier,shape=RoundedCornerShape(18.dp),color=Surface,tonalElevation=0.dp,border=androidx.compose.foundation.BorderStroke(1.dp,Border)){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(9.dp),content=content)}
@Composable private fun PrimaryButton(text:String,onClick:()->Unit,modifier:Modifier=Modifier) = Button(onClick=onClick,modifier=modifier,shape=RoundedCornerShape(13.dp),colors=ButtonDefaults.buttonColors(containerColor=Cedar,contentColor=Navy)){Text(text,fontWeight=FontWeight.Bold)}
@Composable private fun GhostButton(text:String,onClick:()->Unit,modifier:Modifier=Modifier) = OutlinedButton(onClick=onClick,modifier=modifier,shape=RoundedCornerShape(13.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Border)){Text(text,color=Text)}

@Composable private fun HomeScreen(tasks:List<WorkTask>, active:Checkpoint?, onClose:()->Unit,onTasks:()->Unit) {
    val done=tasks.count{it.status=="done"}; val total=tasks.size; val minutes=tasks.filter{it.status!="done"}.sumOf{it.minutes}
    Page("لوحة اليوم", LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE، d MMMM"))) {
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Stat("المكتملة","$done/$total",Cedar,Modifier.weight(1f)); Stat("الوقت المتبقي","$minutes د",Amber,Modifier.weight(1f)); Stat("الأفكار","محفوظة",Muted,Modifier.weight(1f))
        }
        Panel { Text("المهام الثلاث الأساسية",color=Cedar,fontWeight=FontWeight.Bold); tasks.filter{it.status!="done"}.take(3).forEach { Text("• ${it.title}",color=Text) }; if(tasks.none{it.status!="done"}) Text("لا توجد مهام متبقية لليوم.",color=Muted); GhostButton("إدارة المهام",onTasks,Modifier.fillMaxWidth()) }
        active?.let { Panel { Text("أنت توقفت هنا",color=Amber,fontWeight=FontWeight.Bold); Text(it.project,color=Text,fontWeight=FontWeight.Bold); Text(it.nextStep,color=Muted); Text("افتح تبويب التوقف لاستئناف العمل.",color=Cedar,fontSize=12.sp) } }
        Panel { Text("نهاية الدوام",color=Text,fontWeight=FontWeight.Bold,fontSize=18.sp); Text("التطبيق يساعدك على الإغلاق في الوقت، لا على العمل بلا نهاية.",color=Muted); PrimaryButton("مراجعة اليوم وحفظ نقطة التوقف",onClose,Modifier.fillMaxWidth()) }
    }
}

@Composable private fun Stat(label:String,value:String,color:Color,modifier:Modifier){Panel(modifier){Text(value,color=color,fontWeight=FontWeight.ExtraBold,fontSize=20.sp);Text(label,color=Muted,fontSize=11.sp)}}

@Composable private fun TasksScreen(tasks:List<WorkTask>,db:CompanionDatabase,reload:()->Unit) {
    var add by remember{mutableStateOf(false)}
    Page("المهام","رتّب يومك حول ثلاث أولويات حقيقية") {
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){PrimaryButton("+ مهمة",{add=true},Modifier.weight(1f));GhostButton("نقل غير المنجز للغد",{db.carryIncomplete();reload()},Modifier.weight(1f))}
        if(tasks.isEmpty()) Panel{Text("ابدأ بإضافة مهمة واحدة واضحة.",color=Muted)}
        tasks.forEach { task -> TaskCard(task,{db.taskStatus(task.id,it);reload()},{db.deleteTask(task.id);reload()}) }
    }
    if(add) AddTaskDialog({add=false}){title,project,category,priority,minutes->db.addTask(title,project,category,priority,minutes);reload();add=false}
}

@Composable private fun TaskCard(task:WorkTask,onStatus:(String)->Unit,onDelete:()->Unit){Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column(Modifier.weight(1f)){Text(task.title,color=if(task.status=="done") Muted else Text,fontWeight=FontWeight.Bold);Text(listOf(task.project,task.category,"${task.minutes} د").filter{it.isNotBlank()}.joinToString(" · "),color=Muted,fontSize=12.sp)};Text(when(task.priority){"urgent"->"عاجلة";"important"->"مهمة";else->"عادية"},color=if(task.priority=="urgent")Danger else Amber,fontSize=12.sp)};Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){if(task.status!="done") GhostButton("بدء",{onStatus("in_progress")},Modifier.weight(1f));PrimaryButton(if(task.status=="done")"إعادة فتح" else "إكمال",{onStatus(if(task.status=="done")"pending" else "done")},Modifier.weight(1f));TextButton(onClick=onDelete){Text("حذف",color=Danger)}}}}

@Composable private fun AddTaskDialog(close:()->Unit,save:(String,String,String,String,Int)->Unit){var title by remember{mutableStateOf("")};var project by remember{mutableStateOf("")};var category by remember{mutableStateOf("برمجة")};var priority by remember{mutableStateOf("normal")};var minutes by remember{mutableStateOf("30")};FormDialog("مهمة جديدة",close,{save(title.trim(),project.trim(),category,priority,minutes.toIntOrNull()?:30)},title.isNotBlank()){Field("عنوان المهمة",title){title=it};Field("المشروع",project){project=it};Text("التصنيف",color=Muted);ChoiceRow(listOf("برمجة","بحث","إدارة","تعلم","مراسلات","شخصية"),category){category=it};Text("الأولوية",color=Muted);ChoiceRow(listOf("urgent","important","normal"),priority){priority=it};Field("الوقت المتوقع بالدقائق",minutes){minutes=it}}}

@Composable private fun IdeasScreen(ideas:List<Idea>,db:CompanionDatabase,reload:()->Unit){var add by remember{mutableStateOf(false)};Page("بنك الأفكار","الفكرة ليست مهمة حتى تقرر تحويلها"){PrimaryButton("+ حفظ فكرة",{add=true},Modifier.fillMaxWidth());if(ideas.isEmpty())Panel{Text("مساحة هادئة للأفكار دون موعد تنفيذ.",color=Muted)};ideas.forEach{idea->Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column(Modifier.weight(1f)){Text(idea.title,color=Text,fontWeight=FontWeight.Bold);if(idea.details.isNotBlank())Text(idea.details,color=Muted);if(idea.project.isNotBlank())Text(idea.project,color=Cedar,fontSize=12.sp)};Text(idea.tier,color=if(idea.tier=="P0")Danger else Amber,fontWeight=FontWeight.Bold)};TextButton(onClick={db.deleteIdea(idea.id);reload()}){Text("حذف",color=Danger)}}}};if(add)AddIdeaDialog({add=false}){a,b,c,d->db.addIdea(a,b,c,d);reload();add=false}}

@Composable private fun AddIdeaDialog(close:()->Unit,save:(String,String,String,String)->Unit){var title by remember{mutableStateOf("")};var details by remember{mutableStateOf("")};var project by remember{mutableStateOf("")};var tier by remember{mutableStateOf("P2")};FormDialog("فكرة جديدة",close,{save(title.trim(),details.trim(),project.trim(),tier)},title.isNotBlank()){Field("عنوان الفكرة",title){title=it};Field("لماذا تستحق الحفظ؟",details,true){details=it};Field("المشروع المرتبط",project){project=it};ChoiceRow(listOf("P0","P1","P2","Archive"),tier){tier=it}}}

@Composable private fun CheckpointsScreen(items:List<Checkpoint>,db:CompanionDatabase,reload:()->Unit){var add by remember{mutableStateOf(false)};Page("نقطة التوقف","احفظ السياق ثم أغلق العمل براحة"){PrimaryButton("+ حفظ نقطة توقف",{add=true},Modifier.fillMaxWidth());if(items.isEmpty())Panel{Text("لا توجد نقطة توقف. أنشئ واحدة قبل مغادرة مشروعك.",color=Muted)};items.forEach{c->Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(c.project,color=Text,fontWeight=FontWeight.Bold,fontSize=18.sp);Text(if(c.active)"نشطة" else "مستأنفة",color=if(c.active)Cedar else Muted)};Detail("آخر إنجاز",c.achievement);Detail("أين توقفت",c.stoppedAt);Detail("المشكلة",c.problem);Detail("الخطوة التالية",c.nextStep);if(c.active)PrimaryButton("استأنفت العمل",{db.resumeCheckpoint(c.id);reload()},Modifier.fillMaxWidth())}}};if(add)AddCheckpointDialog({add=false}){a,b,c,d,e->db.addCheckpoint(a,b,c,d,e);reload();add=false}}

@Composable private fun Detail(label:String,value:String){if(value.isNotBlank()){Text(label,color=Cedar,fontSize=12.sp);Text(value,color=Text)}}
@Composable private fun AddCheckpointDialog(close:()->Unit,save:(String,String,String,String,String)->Unit){var project by remember{mutableStateOf("")};var achievement by remember{mutableStateOf("")};var stop by remember{mutableStateOf("")};var problem by remember{mutableStateOf("")};var next by remember{mutableStateOf("")};FormDialog("نقطة توقف",close,{save(project.trim(),achievement.trim(),stop.trim(),problem.trim(),next.trim())},project.isNotBlank()&&next.isNotBlank()){Field("المشروع",project){project=it};Field("آخر إنجاز",achievement,true){achievement=it};Field("أين توقفت؟",stop,true){stop=it};Field("المشكلة الحالية",problem,true){problem=it};Field("أول خطوة عند العودة",next,true){next=it}}}

@Composable private fun GithubScreen(){val context=LocalContext.current;var username by remember{mutableStateOf("")};Page("GitHub Monitor","نسخة القراءة الآمنة"){Panel{Text("هذه النسخة لا تطلب رمزًا سريًا ولا تملك صلاحية تعديل مستودعاتك.",color=Text);Text("أدخل اسم المستخدم لفتح ملفه ومستودعاته العامة. المستودعات الخاصة ستُربط لاحقًا عبر OAuth للقراءة فقط.",color=Muted);Field("اسم مستخدم GitHub",username){username=it};PrimaryButton("فتح المستودعات العامة",{if(username.isNotBlank())context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/${username.trim()}?tab=repositories")))},Modifier.fillMaxWidth())};Panel{Text("حدود أمنية مقصودة",color=Amber,fontWeight=FontWeight.Bold);Text("لا كلمات مرور، لا Personal Access Token داخل التطبيق، ولا صلاحيات كتابة أو حذف.",color=Muted)}}}

@Composable private fun SettingsScreen(db:CompanionDatabase){
    val context=LocalContext.current
    var end by remember{mutableStateOf(db.getSetting("work_end","15:30"))}
    var before by remember{mutableStateOf(db.getSetting("remind_before","15"))}
    var feedback by remember{mutableStateOf<String?>(null)}
    var pendingSchedule by remember{mutableStateOf<WorkSchedule?>(null)}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ granted ->
        val schedule = pendingSchedule
        if (granted && schedule != null) {
            db.setSetting("reminders_enabled","true")
            feedback = if (ReminderScheduler.schedule(context,schedule) is ReminderScheduleResult.Scheduled) "تم حفظ الموعد وتفعيل التذكيرات المحلية." else "حُفظ الموعد، لكن Android لم يسمح بالإشعارات."
        } else {
            db.setSetting("reminders_enabled","false")
            feedback = "تم حفظ الموعد، لكن الإشعارات غير مفعّلة. يمكنك السماح بها لاحقًا من إعدادات Android."
        }
        pendingSchedule = null
    }
    Page("الإعدادات","حدّد وقت الإغلاق واحمِ وقت الراحة"){
        Panel{
            Field("نهاية الدوام (HH:mm)",end){end=it};Field("التذكير قبلها بالدقائق",before){before=it}
            PrimaryButton("حفظ وتفعيل التنبيهات",{
                WorkSchedule.parse(end,before).onSuccess { schedule ->
                    db.setSetting("work_end",schedule.serializedTime);db.setSetting("remind_before",schedule.beforeMinutes.toString())
                    if(Build.VERSION.SDK_INT>=33 && !ReminderScheduler.canPostNotifications(context)) { pendingSchedule=schedule; permission.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    else { db.setSetting("reminders_enabled","true"); feedback = if(ReminderScheduler.schedule(context,schedule) is ReminderScheduleResult.Scheduled) "تم حفظ الموعد وتفعيل التذكيرات المحلية." else "حُفظ الموعد، لكن Android لم يسمح بالإشعارات." }
                }.onFailure { feedback=it.message ?: "تحقق من وقت نهاية الدوام." }
            },Modifier.fillMaxWidth())
            feedback?.let { Text(it,color=if(it.startsWith("تم")) Cedar else Amber) }
        }
        Panel{Text("الخصوصية",color=Text,fontWeight=FontWeight.Bold);Text("المهام والأفكار ونقاط التوقف محفوظة محليًا داخل الهاتف. لا توجد مزامنة سحابية في هذه النسخة.",color=Muted);Text("CÈDRE Companion Native · Beta 0.2.0",color=Cedar,fontSize=12.sp)}
    }
}

@Composable private fun Field(label:String,value:String,multiline:Boolean=false,onChange:(String)->Unit){OutlinedTextField(value,onChange,Modifier.fillMaxWidth(),label={Text(label)},minLines=if(multiline)3 else 1,maxLines=if(multiline)6 else 1,colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Cedar,unfocusedBorderColor=Border,focusedTextColor=Text,unfocusedTextColor=Text,focusedLabelColor=Cedar,unfocusedLabelColor=Muted),shape=RoundedCornerShape(13.dp))}
@Composable private fun ChoiceRow(values:List<String>,selected:String,onSelect:(String)->Unit){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){values.forEach{v->FilterChip(selected=selected==v,onClick={onSelect(v)},label={Text(v,fontSize=11.sp)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=Cedar,selectedLabelColor=Navy),border=FilterChipDefaults.filterChipBorder(enabled=true,selected=selected==v,borderColor=Border,selectedBorderColor=Cedar))}}}
@Composable private fun FormDialog(title:String,close:()->Unit,save:()->Unit,enabled:Boolean,content:@Composable ColumnScope.()->Unit){AlertDialog(onDismissRequest=close,title={Text(title,color=Text)},text={Column(Modifier.fillMaxWidth().heightIn(max=520.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)},confirmButton={Button(onClick=save,enabled=enabled,colors=ButtonDefaults.buttonColors(containerColor=Cedar,contentColor=Navy)){Text("حفظ")}},dismissButton={TextButton(onClick=close){Text("إلغاء",color=Muted)}},containerColor=Surface)}
