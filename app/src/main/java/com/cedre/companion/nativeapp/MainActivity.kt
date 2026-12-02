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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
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
    val model: CompanionViewModel = viewModel()
    val state = model.state
    var tab by remember { mutableStateOf(Tab.HOME) }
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
                Tab.HOME -> HomeScreen(state.tasks, state.checkpoints.firstOrNull{it.active}, onClose={tab=Tab.CHECKPOINT}, onTasks={tab=Tab.TASKS})
                Tab.TASKS -> TasksScreen(state.tasks, model)
                Tab.IDEAS -> IdeasScreen(state.ideas, model)
                Tab.CHECKPOINT -> CheckpointsScreen(state.checkpoints, model)
                Tab.GITHUB -> GithubScreen()
                Tab.SETTINGS -> SettingsScreen(state, model)
            }
            state.message?.let { message -> Snackbar(modifier=Modifier.align(Alignment.BottomCenter).padding(16.dp), action={TextButton(onClick=model::dismissMessage){Text("إخفاء",color=Cedar)}}){Text(message)} }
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

@Composable private fun TasksScreen(tasks:List<WorkTask>,model:CompanionViewModel) {
    var add by remember{mutableStateOf(false)}
    var editing by remember{mutableStateOf<WorkTask?>(null)}
    var deleteCandidate by remember{mutableStateOf<WorkTask?>(null)}
    Page("المهام","رتّب يومك حول ثلاث أولويات حقيقية") {
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){PrimaryButton("+ مهمة",{add=true},Modifier.weight(1f));GhostButton("نقل غير المنجز للغد",model::carryIncomplete,Modifier.weight(1f))}
        if(tasks.isEmpty()) Panel{Text("ابدأ بإضافة مهمة واحدة واضحة.",color=Muted)}
        tasks.forEach { task -> TaskCard(task,{model.setTaskStatus(task.id,it)},{deleteCandidate=task},{editing=task}) }
    }
    if(add) AddTaskDialog({add=false}){title,project,category,priority,minutes->model.addTask(title,project,category,priority,minutes);add=false}
    editing?.let { task -> EditTaskDialog(task,{editing=null}){title,project,category,priority,minutes->model.updateTask(task.id,title,project,category,priority,minutes);editing=null} }
    deleteCandidate?.let { task -> ConfirmDeleteDialog("حذف المهمة؟","سيُحذف «${task.title}» من هذا الجهاز.",{deleteCandidate=null}){model.deleteTask(task.id);deleteCandidate=null} }
}

@Composable private fun TaskCard(task:WorkTask,onStatus:(String)->Unit,onDelete:()->Unit,onEdit:()->Unit){Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column(Modifier.weight(1f)){Text(task.title,color=if(task.status=="done") Muted else Text,fontWeight=FontWeight.Bold);Text(listOf(task.project,task.category,"${task.minutes} د").filter{it.isNotBlank()}.joinToString(" · "),color=Muted,fontSize=12.sp)};Text(when(task.priority){"urgent"->"عاجلة";"important"->"مهمة";else->"عادية"},color=if(task.priority=="urgent")Danger else Amber,fontSize=12.sp)};Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){if(task.status!="done") GhostButton("بدء",{onStatus("in_progress")},Modifier.weight(1f));PrimaryButton(if(task.status=="done")"إعادة فتح" else "إكمال",{onStatus(if(task.status=="done")"pending" else "done")},Modifier.weight(1f));TextButton(onClick=onEdit){Text("تعديل",color=Cedar)};TextButton(onClick=onDelete){Text("حذف",color=Danger)}}}}

@Composable private fun AddTaskDialog(close:()->Unit,save:(String,String,String,String,Int)->Unit){var title by remember{mutableStateOf("")};var project by remember{mutableStateOf("")};var category by remember{mutableStateOf("برمجة")};var priority by remember{mutableStateOf("normal")};var minutes by remember{mutableStateOf("30")};FormDialog("مهمة جديدة",close,{save(title.trim(),project.trim(),category,priority,minutes.toIntOrNull()?:30)},title.isNotBlank()){Field("عنوان المهمة",title){title=it};Field("المشروع",project){project=it};Text("التصنيف",color=Muted);ChoiceRow(listOf("برمجة","بحث","إدارة","تعلم","مراسلات","شخصية"),category){category=it};Text("الأولوية",color=Muted);ChoiceRow(listOf("urgent","important","normal"),priority){priority=it};Field("الوقت المتوقع بالدقائق",minutes){minutes=it}}}
@Composable private fun EditTaskDialog(task:WorkTask,close:()->Unit,save:(String,String,String,String,Int)->Unit){var title by remember{mutableStateOf(task.title)};var project by remember{mutableStateOf(task.project)};var category by remember{mutableStateOf(task.category)};var priority by remember{mutableStateOf(task.priority)};var minutes by remember{mutableStateOf(task.minutes.toString())};FormDialog("تعديل المهمة",close,{save(title.trim(),project.trim(),category,priority,minutes.toIntOrNull()?:-1)},title.isNotBlank()){Field("عنوان المهمة",title){title=it};Field("المشروع",project){project=it};Text("التصنيف",color=Muted);ChoiceRow(TASK_CATEGORIES.toList(),category){category=it};Text("الأولوية",color=Muted);ChoiceRow(TASK_PRIORITIES.toList(),priority){priority=it};Field("الوقت المتوقع بالدقائق",minutes){minutes=it}}}

@Composable private fun IdeasScreen(ideas:List<Idea>,model:CompanionViewModel){var add by remember{mutableStateOf(false)};var editing by remember{mutableStateOf<Idea?>(null)};var deleteCandidate by remember{mutableStateOf<Idea?>(null)};Page("بنك الأفكار","الفكرة ليست مهمة حتى تقرر تحويلها"){PrimaryButton("+ حفظ فكرة",{add=true},Modifier.fillMaxWidth());if(ideas.isEmpty())Panel{Text("مساحة هادئة للأفكار دون موعد تنفيذ.",color=Muted)};ideas.forEach{idea->Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column(Modifier.weight(1f)){Text(idea.title,color=Text,fontWeight=FontWeight.Bold);if(idea.details.isNotBlank())Text(idea.details,color=Muted);if(idea.project.isNotBlank())Text(idea.project,color=Cedar,fontSize=12.sp)};Text(idea.tier,color=if(idea.tier=="P0")Danger else Amber,fontWeight=FontWeight.Bold)};Row{TextButton(onClick={editing=idea}){Text("تعديل",color=Cedar)};TextButton(onClick={deleteCandidate=idea}){Text("حذف",color=Danger)}}}}};if(add)AddIdeaDialog({add=false}){a,b,c,d->model.addIdea(a,b,c,d);add=false};editing?.let{idea->EditIdeaDialog(idea,{editing=null}){a,b,c,d->model.updateIdea(idea.id,a,b,c,d);editing=null}};deleteCandidate?.let{idea->ConfirmDeleteDialog("حذف الفكرة؟","سيُحذف «${idea.title}» من هذا الجهاز.",{deleteCandidate=null}){model.deleteIdea(idea.id);deleteCandidate=null}}}

@Composable private fun AddIdeaDialog(close:()->Unit,save:(String,String,String,String)->Unit){var title by remember{mutableStateOf("")};var details by remember{mutableStateOf("")};var project by remember{mutableStateOf("")};var tier by remember{mutableStateOf("P2")};FormDialog("فكرة جديدة",close,{save(title.trim(),details.trim(),project.trim(),tier)},title.isNotBlank()){Field("عنوان الفكرة",title){title=it};Field("لماذا تستحق الحفظ؟",details,true){details=it};Field("المشروع المرتبط",project){project=it};ChoiceRow(listOf("P0","P1","P2","Archive"),tier){tier=it}}}
@Composable private fun EditIdeaDialog(idea:Idea,close:()->Unit,save:(String,String,String,String)->Unit){var title by remember{mutableStateOf(idea.title)};var details by remember{mutableStateOf(idea.details)};var project by remember{mutableStateOf(idea.project)};var tier by remember{mutableStateOf(idea.tier)};FormDialog("تعديل الفكرة",close,{save(title.trim(),details.trim(),project.trim(),tier)},title.isNotBlank()){Field("عنوان الفكرة",title){title=it};Field("لماذا تستحق الحفظ؟",details,true){details=it};Field("المشروع المرتبط",project){project=it};ChoiceRow(IDEA_TIERS.toList(),tier){tier=it}}}

@Composable private fun CheckpointsScreen(items:List<Checkpoint>,model:CompanionViewModel){var add by remember{mutableStateOf(false)};Page("نقطة التوقف","احفظ السياق ثم أغلق العمل براحة"){PrimaryButton("+ حفظ نقطة توقف",{add=true},Modifier.fillMaxWidth());if(items.isEmpty())Panel{Text("لا توجد نقطة توقف. أنشئ واحدة قبل مغادرة مشروعك.",color=Muted)};items.forEach{c->Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(c.project,color=Text,fontWeight=FontWeight.Bold,fontSize=18.sp);Text(if(c.active)"نشطة" else "مستأنفة",color=if(c.active)Cedar else Muted)};Detail("آخر إنجاز",c.achievement);Detail("أين توقفت",c.stoppedAt);Detail("المشكلة",c.problem);Detail("الخطوة التالية",c.nextStep);if(c.active)PrimaryButton("استأنفت العمل",{model.resumeCheckpoint(c.id)},Modifier.fillMaxWidth())}}};if(add)AddCheckpointDialog({add=false}){a,b,c,d,e->model.addCheckpoint(a,b,c,d,e);add=false}}

@Composable private fun Detail(label:String,value:String){if(value.isNotBlank()){Text(label,color=Cedar,fontSize=12.sp);Text(value,color=Text)}}
@Composable private fun AddCheckpointDialog(close:()->Unit,save:(String,String,String,String,String)->Unit){var project by remember{mutableStateOf("")};var achievement by remember{mutableStateOf("")};var stop by remember{mutableStateOf("")};var problem by remember{mutableStateOf("")};var next by remember{mutableStateOf("")};FormDialog("نقطة توقف",close,{save(project.trim(),achievement.trim(),stop.trim(),problem.trim(),next.trim())},project.isNotBlank()&&next.isNotBlank()){Field("المشروع",project){project=it};Field("آخر إنجاز",achievement,true){achievement=it};Field("أين توقفت؟",stop,true){stop=it};Field("المشكلة الحالية",problem,true){problem=it};Field("أول خطوة عند العودة",next,true){next=it}}}

@Composable private fun GithubScreen(){
    val context=LocalContext.current;var username by remember{mutableStateOf("")};val valid=GitHubUsername.isValid(username)
    Page("GitHub Monitor","نسخة القراءة الآمنة"){
        Panel{
            Text("هذه النسخة لا تطلب رمزًا سريًا ولا تملك صلاحية تعديل مستودعاتك.",color=Text)
            Text("أدخل اسم المستخدم لفتح ملفه ومستودعاته العامة. المستودعات الخاصة ستُربط لاحقًا عبر OAuth للقراءة فقط.",color=Muted)
            Field("اسم مستخدم GitHub",username){username=it}
            if(username.isNotBlank()&&!valid)Text("أدخل اسم مستخدم GitHub صالحًا فقط.",color=Danger,fontSize=12.sp)
            Button(enabled=valid,onClick={
                val uri=Uri.Builder().scheme("https").authority("github.com").appendPath(username.trim()).appendQueryParameter("tab","repositories").build()
                context.startActivity(Intent(Intent.ACTION_VIEW,uri))
            },modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(13.dp),colors=ButtonDefaults.buttonColors(containerColor=Cedar,contentColor=Navy)){Text("فتح المستودعات العامة",fontWeight=FontWeight.Bold)}
        }
        Panel{Text("حدود أمنية مقصودة",color=Amber,fontWeight=FontWeight.Bold);Text("لا كلمات مرور، لا Personal Access Token داخل التطبيق، ولا صلاحيات كتابة أو حذف.",color=Muted)}
    }
}

@Composable private fun SettingsScreen(state:CompanionUiState,model:CompanionViewModel){
    var end by remember(state.workEnd){mutableStateOf(state.workEnd)}
    var before by remember(state.remindBefore){mutableStateOf(state.remindBefore)}
    var pendingSchedule by remember{mutableStateOf<WorkSchedule?>(null)}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ granted ->
        val schedule = pendingSchedule
        if (granted && schedule != null) {
            model.enableRemindersAfterPermission(schedule)
        } else {
            model.notificationPermissionDenied()
        }
        pendingSchedule = null
    }
    Page("الإعدادات","حدّد وقت الإغلاق واحمِ وقت الراحة"){
        Panel{
            Field("نهاية الدوام (HH:mm)",end){end=it};Field("التذكير قبلها بالدقائق",before){before=it}
            PrimaryButton("حفظ وتفعيل التنبيهات",{
                WorkSchedule.parse(end,before).onSuccess { schedule ->
                    model.saveSchedule(schedule) { result ->
                        if (result is ReminderScheduleResult.NotificationPermissionRequired) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                pendingSchedule = schedule
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                model.notificationPermissionDenied()
                            }
                        }
                    }
                }
            },Modifier.fillMaxWidth())
            Text("قد يؤخر Android التنبيه قليلًا لتوفير البطارية؛ لا يستخدم التطبيق إذن المنبّه الدقيق.",color=Muted,fontSize=12.sp)
        }
        BackupPanel(model)
        Panel{Text("الخصوصية",color=Text,fontWeight=FontWeight.Bold);Text("المهام والأفكار ونقاط التوقف محفوظة محليًا داخل الهاتف. لا توجد مزامنة سحابية في هذه النسخة.",color=Muted);Text("CÈDRE Companion Native · Beta 0.2.0",color=Cedar,fontSize=12.sp)}
    }
}

@Composable private fun BackupPanel(model: CompanionViewModel) {
    var destination by remember { mutableStateOf<Uri?>(null) }
    var restore by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        restore = false
        destination = uri
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        restore = true
        destination = uri
    }
    Panel {
        Text("النسخ الاحتياطي", color = Text, fontWeight = FontWeight.Bold)
        Text("احفظ المهام والأفكار ونقاط التوقف في ملف مشفر بكلمة مرور. الاستعادة متاحة لمساحة عمل فارغة فقط، ولا تشمل إعدادات التنبيهات.", color = Muted)
        Button(onClick = { restore = false; export.launch("CEDRE-Companion-${LocalDate.now()}.cedrebackup") }, enabled = !model.backupBusy, modifier = Modifier.fillMaxWidth()) { Text("تصدير نسخة مشفرة") }
        OutlinedButton(onClick = { restore = true; importPicker.launch(arrayOf("application/octet-stream", "*/*")) }, enabled = !model.backupBusy, modifier = Modifier.fillMaxWidth()) { Text("استعادة نسخة مشفرة") }
        if (model.backupBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
    destination?.let { uri ->
        fun dismiss() { destination = null; password = ""; confirmation = "" }
        AlertDialog(
            onDismissRequest = { dismiss() },
            title = { Text(if (restore) "استعادة البيانات" else "حماية النسخة الاحتياطية") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (restore) "أدخل كلمة مرور النسخة. لن تُستبدل بيانات موجودة." else "اختر كلمة مرور قوية من 12 حرفًا على الأقل. لا يمكن استعادة الملف دونها. اختر موقعًا خاصًا بك.")
                    OutlinedTextField(password, { if (it.length <= 128) password = it }, label = { Text("كلمة المرور") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                    if (!restore) OutlinedTextField(confirmation, { if (it.length <= 128) confirmation = it }, label = { Text("تأكيد كلمة المرور") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                }
            },
            confirmButton = { Button(enabled = password.length >= 12 && (restore || password == confirmation), onClick = { val secret = password.toCharArray(); dismiss(); model.transferBackup(uri, secret, restore) }) { Text(if (restore) "استعادة" else "تشفير وحفظ") } },
            dismissButton = { TextButton(onClick = { dismiss() }) { Text("إلغاء") } },
        )
    }
}

@Composable private fun Field(label:String,value:String,multiline:Boolean=false,onChange:(String)->Unit){OutlinedTextField(value,onChange,Modifier.fillMaxWidth(),label={Text(label)},minLines=if(multiline)3 else 1,maxLines=if(multiline)6 else 1,colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Cedar,unfocusedBorderColor=Border,focusedTextColor=Text,unfocusedTextColor=Text,focusedLabelColor=Cedar,unfocusedLabelColor=Muted),shape=RoundedCornerShape(13.dp))}
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun ChoiceRow(values: List<String>, selected: String, onSelect: (String) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        values.forEach { value ->
            val label = when (value) {
                "urgent" -> "عاجلة"
                "important" -> "مهمة"
                "normal" -> "عادية"
                else -> value
            }
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Cedar, selectedLabelColor = Navy),
                border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected == value, borderColor = Border, selectedBorderColor = Cedar),
            )
        }
    }
}
@Composable private fun FormDialog(title:String,close:()->Unit,save:()->Unit,enabled:Boolean,content:@Composable ColumnScope.()->Unit){AlertDialog(onDismissRequest=close,title={Text(title,color=Text)},text={Column(Modifier.fillMaxWidth().heightIn(max=520.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)},confirmButton={Button(onClick=save,enabled=enabled,colors=ButtonDefaults.buttonColors(containerColor=Cedar,contentColor=Navy)){Text("حفظ")}},dismissButton={TextButton(onClick=close){Text("إلغاء",color=Muted)}},containerColor=Surface)}
@Composable private fun ConfirmDeleteDialog(title:String,body:String,close:()->Unit,confirm:()->Unit){AlertDialog(onDismissRequest=close,title={Text(title,color=Text)},text={Text(body,color=Muted)},confirmButton={Button(onClick=confirm,colors=ButtonDefaults.buttonColors(containerColor=Danger,contentColor=Navy)){Text("حذف")}},dismissButton={TextButton(onClick=close){Text("إلغاء",color=Muted)}},containerColor=Surface)}
