package cn.studyflow;

import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.*;
import static org.junit.jupiter.api.Assertions.*;

/** 通过真实 HTTP 验证跨用户权限、CSRF、版本及持久化。只允许在回环的专用测试库运行。 */
@SpringBootTest(properties="studyflow.avatar-dir=target/test-avatars",webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
/** 每个场景独立启动，避免多组临时账号共用同一限频窗口。 */
@org.springframework.test.annotation.DirtiesContext(classMode = org.springframework.test.annotation.DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@ActiveProfiles("local")
@org.springframework.context.annotation.Import(cn.studyflow.focus.TestClock.class)
class TaskIT {
    @Autowired cn.studyflow.focus.TestClock clock;
    @Value("${local.server.port}") int port;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;
    final HttpClient client = HttpClient.newHttpClient();
    private Long categoryFixture;
    final List<String> names = new ArrayList<>();
    String cookie, csrf, header, a, b;

    @BeforeEach
    void prepare() throws Exception {
        try (var c = db.getDataSource().getConnection()) {
            assertTrue(c.getMetaData().getURL().startsWith("jdbc:mysql://127.0.0.1:3306/studyflow_test?"));
            assertEquals("studyflow_test",c.getCatalog());
        }
        var r = client.send(request("csrf").build(),HttpResponse.BodyHandlers.ofString());
        cookie = r.headers().firstValue("set-cookie").orElseThrow().split(";")[0];
        var data = json.readTree(r.body()).get("data");
        header = data.get("headerName").asString();
        csrf = data.get("token").asString();
        a = account();
        b = account();
    }

    private String account() throws Exception {
        String name = "task_it_"+UUID.randomUUID();
        String password = UUID.randomUUID().toString();
        if (names.isEmpty()) initialPassword=password;
        if (names.size()==1) secondPassword=password;
        call(null,"POST","register",null,Map.of("username",name,"email",name+"@example.invalid","password",password),201);
        names.add(name);
        return call(null,"POST","login",null,Map.of("username",name,"password",password),200).get("accessToken").asString();
    }
    @AfterEach
    void cleanup() {
        if (noticeFixture!=null) {
            db.update("DELETE FROM announcement_read WHERE announcement_id=?",noticeFixture);
            db.update("DELETE FROM announcement WHERE id=?",noticeFixture);
        }
        for (String group : testGroups) {
            db.update("DELETE FROM study_task WHERE group_id=?",group);
            db.update("DELETE FROM group_member WHERE group_id=?",group);
            db.update("DELETE FROM study_group WHERE id=?",group);
        }
        for (String name : names) {
            Long uid = db.queryForObject("SELECT id FROM app_user WHERE username=? AND email=?",Long.class,name,name+"@example.invalid");
            for (String table:List.of("focus_segment","focus_reward"))
                db.update("DELETE FROM "+table+" WHERE session_id IN (SELECT id FROM focus_session WHERE user_id=?)",uid);
            db.update("DELETE FROM focus_session WHERE user_id=?",uid);
            db.update("DELETE FROM study_task WHERE creator_id=? AND group_id IS NULL",uid);
            db.update("DELETE FROM study_list WHERE user_id=?",uid);
            db.update("DELETE FROM study_tag WHERE user_id=?",uid);
            db.update("DELETE FROM auth_session WHERE user_id=?",uid);
            assertEquals(1,db.update("DELETE FROM app_user WHERE username=? AND id=?",name,uid));
        }
        if (categoryFixture != null)
            db.update("DELETE FROM task_category WHERE id=? AND name=?",categoryFixture,names.getFirst());
    }
    HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/v1/"+path));
    }
    JsonNode call(String token,String method,String path,Integer version,Object body,int expected) throws Exception {
        var req = request(path).header(header,csrf).header("Cookie",cookie).header("Content-Type","application/json");
        if (token != null) req.header("Authorization","Bearer "+token);
        if (version != null) req.header("If-Match","\""+version+"\"");
        req.method(method,body==null?HttpRequest.BodyPublishers.noBody():
                HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        var r = client.send(req.build(),HttpResponse.BodyHandlers.ofString());
        if (expected == 0) return json.readTree(""+r.statusCode());
        assertEquals(expected,r.statusCode(),method+" "+path);
        return json.readTree(r.body()).get("data");
    }
    JsonNode get(String path) throws Exception { return call(a,"GET",path,null,null,200); }
    String create(String path,Object body) throws Exception {
        return call(a,"POST",path,null,body,201).get("id").asString();
    }

    @Test
    void lifecycle() throws Exception {
        String list = create("lists",Map.of("name","阅读"));
        String tag = create("tags",Map.of("name","英语"));
        call(a,"POST","tags",null,Map.of("name","英语"),409);
        String category = get("categories").get(0).get("id").asString();
        String id = create("tasks",Map.of("title","阅读","listId",list,"categoryId",category,
                "tagNames",List.of("英语","英语","复习"),"dueDate","2028-02-29","dueTime","14:00"));
        String p = "tasks/"+id;
        assertEquals(2,get(p).get("tags").size());
        assertEquals(1,get("tasks?keyword=%E9%98%85%E8%AF%BB&status=NOT_STARTED&listId="+list+"&tagId="+tag+
                "&categoryId="+category+"&from=2028-02-29&to=2028-02-29").get("total").asInt());
        assertEquals(1,get("tasks/calendar?from=2028-02-29&to=2028-03-01").size());
        assertEquals(1,get("tasks/counts").get("all").asInt());
        call(a,"PATCH",p,null,Map.of("title","改"),428);
        call(a,"PATCH",p,0,Map.of("creatorId","1"),400);
        call(a,"PATCH",p,0,Map.of("title","改","steps",List.of(Map.of("id","999","title","错","done",true)),
                "tagNames",List.of("必须回滚")),400);
        assertEquals(2,get("tags").size());
        assertEquals(2,get(p).get("tags").size());
        call(a,"PATCH",p,0,Map.of("title","改"),200);
        call(a,"PATCH",p,0,Map.of("title","冲突"),409);
        call(a,"PUT",p+"/progress",1,Map.of("progress",36),200);
        call(a,"PUT",p+"/progress",2,Map.of("progress",36,"note","补充"),200);
        assertEquals(1,get(p+"/history").get("total").asInt());
        call(a,"PUT",p+"/completion",3,Map.of("completed",true),200);
        assertTrue(get(p).get("completedAt").isString());
        call(a,"PUT",p+"/completion",4,Map.of("completed",false),200);
        assertEquals(36,get(p).get("progress").asInt());
        assertTrue(get(p).get("completedAt").isNull());
        call(a,"DELETE",p,5,null,200);
        call(a,"PATCH",p,6,Map.of("title","禁止"),404);
        assertEquals(0,get("tasks").get("total").asInt());
        assertEquals(1,get("tasks?view=trash").get("total").asInt());
        call(a,"PATCH","lists/"+list,0,Map.of("name","新名称"),200);
        call(a,"DELETE","lists/"+list,1,null,200);
        call(a,"PATCH","tags/"+tag,0,Map.of("name","英语二"),200);
        call(a,"DELETE","tags/"+tag,1,null,200);
        call(a,"POST",p+"/restore",9,null,200);
        assertTrue(get(p).get("listId").isNull());
        assertEquals(1,get(p).get("tags").size());
        assertEquals(3,get(p+"/history").get("total").asInt());
        call(a,"DELETE",p+"/permanent",10,null,404);
        call(a,"DELETE",p,10,null,200);
        call(a,"DELETE",p+"/permanent",11,null,200);
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM progress_record WHERE task_id=?",Integer.class,id));
        assertEquals(1,get("tags").size());
    }

    @Test
    void stepsAndIsolation() throws Exception {
        String p = "tasks/"+create("tasks",Map.of("title","测试"));
        String l = create("lists",Map.of("name","本人"));
        String tag = create("tags",Map.of("name","本人"));
        call(b,"POST","tasks",null,Map.of("title","越权","listId",l),404);
        call(b,"DELETE","tags/"+tag,0,null,404);
        call(b,"POST","tasks",null,Map.of("title","越权","tagIds",List.of(tag)),400);
        call(b,"GET",p,null,null,404);
        call(b,"GET",p+"/history",null,null,404);
        call(b,"DELETE",p,0,null,404);
        call(a,"PUT",p+"/progress",0,Map.of("progress",101),400);
        call(a,"PUT",p+"/progress",0,Map.of("progress",1.5),400);
        String first = createStep(p,0,"第一");
        String second = createStep(p,1,"第二");
        call(b,"PATCH",first,2,Map.of("done",true),404);
        call(a,"PATCH",first,2,Map.of("title","改","done",true),200);
        assertEquals(50,get(p).get("progress").asInt());
        call(a,"PUT",p+"/progress",3,Map.of("progress",10),409);
        call(a,"PUT",p+"/completion",3,Map.of("completed",true),409);
        call(a,"PUT",p+"/completion",3,Map.of("completed",true,"confirmRemaining",true),200);
        call(a,"PUT",p+"/completion",4,Map.of("completed",false),200);
        assertEquals(50,get(p).get("progress").asInt());
        call(a,"DELETE",second,5,null,200);
        call(a,"DELETE",first,6,null,200);
        assertEquals(100,get(p).get("progress").asInt());
        assertEquals(4,get(p+"/history").get("total").asInt());
    }
    String createStep(String path,int version,String title) throws Exception {
        var r = call(a,"POST",path+"/steps",version,Map.of("title",title),201);
        return path+"/steps/"+r.get("steps").get(version).get("id").asString();
    }

    @Test
    void concurrentWrites() throws Exception {
        String p = "tasks/"+create("tasks",Map.of("title","并发"));
        try (var pool = Executors.newFixedThreadPool(2)) {
            Callable<Integer> job = () -> call(a,"PUT",p+"/progress",0,Map.of("progress",30),0).asInt();
            var results = pool.invokeAll(List.of(job,job));
            assertEquals(Set.of(200,409),Set.of(results.get(0).get(),results.get(1).get()));
            assertEquals(1,get(p+"/history").get("total").asInt());
        }
    }

    /** 同名标签按账号独立创建，跨年日历包含区间两端，不能穿透私人任务边界。 */
    @Test
    void calendarAcrossYears() throws Exception {
        String range = "tasks/calendar?from=2027-12-31&to=2028-01-01";
        String tag = create("tags", Map.of("name", "跨年"));
        for (String date : List.of("2027-12-30", "2027-12-31", "2028-01-01", "2028-01-02")) {
            create("tasks", Map.of("title", date, "dueDate", date, "tagNames", List.of("跨年")));
        }
        var calendar = get(range);
        assertEquals(2, calendar.size());
        assertEquals("2027-12-31", calendar.get("2027-12-31").get(0).get("title").asString());
        assertEquals("2028-01-01", calendar.get("2028-01-01").get(0).get("title").asString());
        assertEquals(0, call(b, "GET", range, null, null, 200).size());
        call(b, "POST", "tasks", null, Map.of("title", "独立标签", "tagNames", List.of("跨年")), 201);
        assertNotEquals(tag, call(b, "GET", "tags", null, null, 200).get(0).get("id").asString());
    }

    @Test
    void datesAndPaging() throws Exception {
        var day = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai"));
        for (int offset : List.of(6,0,1,7)) {
            create("tasks",Map.of("title","日期"+offset,"dueDate",day.plusDays(offset).toString()));
        }
        create("tasks",Map.of("title","未定"));
        var data = get("tasks?view=week&page=2&size=1");
        assertEquals(3,data.get("total").asInt());
        assertEquals("日期1",data.get("items").get(0).get("title").asString());
        assertEquals(1,get("tasks?view=today").get("total").asInt());
        assertEquals(1,get("tasks?view=tomorrow").get("total").asInt());
        assertEquals(5,get("tasks?view=inbox").get("total").asInt());
        call(a,"GET","tasks?size=101",null,null,400);
        call(a,"GET","tasks?view=unknown",null,null,400);
        call(a,"GET","admin/categories",null,null,403);
        call(a,"POST","tasks",null,Map.of("categoryId","99999999999999","title","无效"),400);
    }

    @Test
    void disabledCategoryRetainsExistingReference() throws Exception {
        // 仅变更本轮随机命名的测试类别，不停用任何基础类别。
        String name = names.getFirst();
        db.update("INSERT INTO task_category(name) VALUES(?)",name);
        categoryFixture = db.queryForObject("SELECT id FROM task_category WHERE name=?",Long.class,name);
        var draft = Map.of("title","旧类别","categoryId",categoryFixture.toString());
        String path = "tasks/"+create("tasks",draft);
        db.update("UPDATE task_category SET enabled=0 WHERE id=?",categoryFixture);
        call(a,"POST","tasks",null,draft,400);
        call(a,"PATCH",path,0,draft,200);
        assertEquals(categoryFixture.toString(),get(path).get("categoryId").asString());
        call(a,"PATCH",path,1,Collections.singletonMap("categoryId",null),200);
        assertTrue(get(path).get("categoryId").isNull());
    }
    final List<String> testGroups = new ArrayList<>();

    private JsonNode group(String token) throws Exception {
        var result=call(token,"POST","groups",null,Map.of("name","协作验证"),201);
        testGroups.add(result.get("id").asString());
        assertEquals("LEADER",result.get("myRole").asString());
        return result;
    }

    /** 两个组交叉验证身份；并发加入仅一次成功，批量添加失败不能留下部分成员。 */
    @Test
    void collaboration() throws Exception {
        var one=group(a);
        var two=group(b);
        String path="groups/"+testGroups.getFirst();
        String second="groups/"+testGroups.getLast();
        String bid=two.get("leaderId").asString();
        var join=Map.of("inviteCode",one.get("inviteCode").asString());
        call(b,"GET",path,null,null,404);
        call(b,"POST","groups/join",null,Map.of("inviteCode","!"),400);
        call(a,"POST",path+"/tasks",null,Map.of("title","越界","assigneeId",bid),400);
        assertEquals(bid,get(path+"/candidates?keyword="+names.getLast()).get("items").get(0).get("id").asString());
        call(a,"POST",path+"/members",0,Map.of("userIds",List.of(bid,"9223372036854775807")),400);
        assertEquals(1,get(path+"/members").size());
        try(var pool=Executors.newVirtualThreadPerTaskExecutor()) {
            Callable<Integer> action=()->call(b,"POST","groups/join",null,join,0).asInt();
            var results=pool.invokeAll(List.of(action,action));
            assertEquals(Set.of(200,409),Set.of(results.getFirst().get(),results.getLast().get()));
        }
        assertTrue(call(b,"GET",path,null,null,200).get("inviteCode").isNull());
        call(b,"POST",path+"/members",null,Map.of("userIds",List.of(bid)),403);
        call(b,"POST",path+"/tasks",null,Map.of("title","越权"),403);
        call(a,"GET",second+"/members",null,null,404);
        call(b,"POST",second+"/members",0,Map.of("userIds",List.of(one.get("leaderId").asString())),200);
        assertEquals("MEMBER",get(second).get("myRole").asString());
        call(a,"GET",second+"/candidates",null,null,403);
        String p="tasks/"+create(path+"/tasks",Map.of("title","验证","assigneeId",bid,"dueDate","2028-02-29",
                "steps",List.of(Map.of("title","阅读","done",false))));
        assertEquals(1,call(b,"GET","tasks?view=assigned",null,null,200).get("total").asInt());
        assertEquals(1,call(b,"GET","tasks/calendar?from=2028-02-29&to=2028-02-29",null,null,200).size());
        call(a,"DELETE",path+"/members/"+bid,null,null,428);
        call(a,"DELETE",path+"/members/"+bid,0,null,409);
        call(a,"DELETE",path+"/members/"+bid,1,null,409);
        call(a,"PUT",p+"/progress",0,Map.of("progress",50),403);
        call(a,"POST",p+"/comments",null,Map.of("body","只读"),403);
        call(b,"POST",p+"/comments",null,Map.of("body","禁止冒名","authorId",bid),400);
        call(b,"POST",p+"/comments",null,Map.of("body","反馈"),201);
        assertEquals(bid,get(p+"/comments").get("items").get(0).get("authorId").asString());
        String step=p+"/steps/"+get(p).get("steps").get(0).get("id").asString();
        call(b,"PATCH",step,0,Map.of("title","篡改"),400);
        call(b,"PATCH",step,0,Map.of("done",true),200);
        assertEquals(100,get(p).get("progress").asInt());
        assertEquals(1,get(p+"/history").get("total").asInt());
        assertEquals(100,get(path).get("members").get(0).get("rate").asInt());
        call(b,"PUT",p+"/completion",1,Map.of("completed",false),200);
        call(b,"PUT",p+"/completion",2,Map.of("completed",true,"confirmRemaining",true),200);
        call(a,"DELETE",path+"/members/"+bid,1,null,200);
        call(b,"GET",p+"/comments",null,null,404);
        call(b,"POST","groups/join",null,join,200);
        assertEquals(2,get(path+"/members").size());
        db.update("UPDATE study_group SET enabled=0 WHERE id=?",testGroups.getFirst());
        call(b,"POST",p+"/comments",null,Map.of("body","停用"),403);
        assertEquals(1,get(p+"/comments").get("total").asInt());
        String manual="tasks/"+call(b,"POST",second+"/tasks",null,Map.of("assigneeId",bid,"title","自测"),201).get("id").asString();
        call(b,"PUT",manual+"/progress",0,Map.of("progress",55),200);
        assertEquals(55,get(manual).get("progress").asInt());
        call(a,"PUT",manual+"/progress",1,Map.of("progress",75),403);
        String personal="tasks/"+create("tasks",Map.of("title","私人"))+"/comments";
        call(a,"POST",personal,null,Map.of("body","个人"),201);
        call(b,"GET",personal,null,null,404);
    }
    /** 修改资料只能影响本人。改密后原 JWT 立即失效。 */
    @Test
    void settings() throws Exception {
        var me=get("me");
        int version=me.get("version").asInt();
        call(a,"PATCH","me",version,Map.of("role","ADMIN"),400);
        call(a,"PATCH","me",version,Map.of("email","invalid"),400);
        call(a,"PATCH","me",version,Map.of("nickname","新昵称","email",names.getFirst()+"@example.invalid"),200);
        assertEquals("新昵称",get("me").get("nickname").asString());
        assertNotEquals("新昵称",call(b,"GET","me",null,null,200).get("nickname").asString());
        call(a,"PATCH","me",version,Map.of("nickname","过期"),409);
        String next=UUID.randomUUID().toString();
        call(a,"PUT","me/password",version+1,Map.of("currentPassword",next,"newPassword",next,"confirmPassword",next),400);
        call(a,"PUT","me/password",version+1,Map.of("currentPassword",initialPassword,"newPassword",next,"confirmPassword",next),200);
        call(a,"GET","me",null,null,401);
        call(null,"POST","login",null,Map.of("username",names.getFirst(),"password",next),200);
    }
    private String initialPassword;
    private HttpResponse<byte[]> upload(byte[] content,int version) throws Exception {
        var bytes=new java.io.ByteArrayOutputStream();
        bytes.write("--sf\r\nContent-Disposition: form-data; name=\"file\"; filename=\"image.png\"\r\nContent-Type: image/png\r\n\r\n".getBytes());
        bytes.write(content);
        bytes.write("\r\n--sf--\r\n".getBytes());
        return client.send(request("me/avatar").header(header,csrf).header("Cookie",cookie)
            .header("Authorization","Bearer "+a).header("If-Match","\""+version+"\"")
            .header("Content-Type","multipart/form-data; boundary=sf")
            .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes.toByteArray())).build(),HttpResponse.BodyHandlers.ofByteArray());
    }

    @Test
    void avatarUpload() throws Exception {
        assertEquals(400,upload("not png".getBytes(),0).statusCode());
        var oversized=new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(4097,1,2),"png",oversized);
        assertEquals(400,upload(oversized.toByteArray(),0).statusCode());
        assertEquals(413,upload(new byte[5242881],0).statusCode());
        var image=new java.awt.image.BufferedImage(900,450,2);
        var bytes=new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image,"png",bytes);
        assertEquals(200,upload(bytes.toByteArray(),0).statusCode());
        String url=get("me").get("avatar").asString();
        assertTrue(url.startsWith("/api/v1/avatars/"));
        String key=url.substring("/api/v1/avatars/".length());
        var picture=client.send(request("avatars/"+key).header("Authorization","Bearer "+b).build(),HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200,picture.statusCode());
        assertEquals(512,javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(picture.body())).getWidth());
        call(null,"GET","avatars/"+key,null,null,401);
        assertEquals(200,upload(bytes.toByteArray(),1).statusCode());
        call(a,"GET","avatars/"+key,null,null,404);
    }
    /** 仅提升本轮随机测试账号，测试结束由原清理流程回收。 */
    private void promote() {
        assertEquals(1,db.update("UPDATE app_user SET role='ADMIN' WHERE username=?",names.getFirst()));
    }

    @Test
    void management() throws Exception {
        String uid=get("me").get("id").asString();
        String bid=call(b,"GET","me",null,null,200).get("id").asString();
        call(a,"GET","admin/users",null,null,403);
        promote();
        String username="task_it_"+UUID.randomUUID();
        String secret=UUID.randomUUID().toString();
        String id=create("admin/users",Map.of("username",username,"nickname","管理测试","enabled",true,"role","LEARNER","password",secret,"email",username+"@example.invalid"));
        names.add(username);
        assertEquals(1,get("admin/users?size=1").get("items").size());
        assertEquals(1,get("admin/users?keyword="+username+"&role=LEARNER").get("total").asInt());
        call(a,"PATCH","admin/users/"+uid,0,Map.of("enabled",false),409);
        call(a,"PATCH","admin/users/"+uid,0,Map.of("role","LEARNER"),409);
        call(a,"PATCH","admin/users/"+id,0,Map.of("enabled",false),200);
        call(null,"POST","login",null,Map.of("username",username,"password",secret),401);
        call(a,"PATCH","admin/users/"+id,1,Map.of("enabled",true,"nickname","改名"),200);
        call(null,"POST","login",null,Map.of("username",username,"password",secret),200);
        String gid=create("admin/groups",Map.of("name","协作","leaderId",uid,"enabled",true));
        testGroups.add(gid);
        call(a,"PATCH","admin/groups/"+gid,0,Map.of("leaderId",bid),400);
        call(a,"POST","groups/"+gid+"/members",0,Map.of("userIds",List.of(bid)),200);
        call(a,"PATCH","admin/groups/"+gid,1,Map.of("leaderId",bid),200);
        assertEquals("MEMBER",get("groups/"+gid).get("myRole").asString());
        call(b,"GET","admin/groups",null,null,403);
        assertEquals(1,get("admin/users?isLeader=true&keyword="+names.get(1)).get("total").asInt());
        assertEquals(1,get("admin/groups?size=1").get("items").size());
        call(a,"PATCH","admin/groups/"+gid,2,Map.of("enabled",false),200);
        assertEquals(2,get("admin/groups/"+gid).get("members").size());
        String cid=create("admin/categories",Map.of("name",names.getFirst(),"enabled",true));
        categoryFixture=Long.valueOf(cid);
        call(a,"POST","admin/categories",null,Map.of("name",names.getFirst(),"enabled",true),409);
        assertEquals(1,get("admin/categories?keyword="+names.getFirst()).get("total").asInt());
        call(a,"PATCH","admin/categories/"+cid,0,Map.of("enabled",false),200);
        call(b,"POST","tasks",null,Map.of("title","无效类别","categoryId",cid),400);
        call(a,"PATCH","admin/users/"+bid,0,Map.of("enabled",false),200);
        call(b,"GET","me",null,null,401);
    }
    /** 同一条私人任务贯穿类别停用及账号停用、重新登录，验证管理员只获得汇总。 */
    @Test
    void categoryAndAccountContinuity() throws Exception {
        promote();
        String category = create("admin/categories", Map.of("name", names.getFirst(), "enabled", true));
        categoryFixture = Long.valueOf(category);
        String owner = call(b, "GET", "me", null, null, 200).get("id").asString();
        Map<String,String> draft = Map.of("title", "保留历史", "categoryId", category);
        String path = "tasks/" + call(b, "POST", "tasks", null, draft, 201).get("id").asString();
        call(a, "GET", path, null, null, 404);
        assertEquals(1, get("admin/categories?keyword=" + names.getFirst()).get("items").get(0).get("count").asInt());
        call(a, "PATCH", "admin/categories/" + category, 0, Map.of("enabled", false), 200);
        call(b, "POST", "tasks", null, draft, 400);
        assertEquals(category, call(b, "GET", path, null, null, 200).get("categoryId").asString());
        call(a, "PATCH", "admin/categories/" + category, 1, Map.of("enabled", true), 200);

        String user = "admin/users/" + owner;
        var credentials = Map.of("username", names.get(1), "password", secondPassword);
        call(a, "PATCH", user, 0, Map.of("enabled", false), 200);
        call(b, "GET", path, null, null, 401);
        call(null, "POST", "login", null, credentials, 401);
        call(a, "PATCH", user, 1, Map.of("enabled", true), 200);
        call(b, "GET", path, null, null, 401);
        String fresh = call(null, "POST", "login", null, credentials, 200).get("accessToken").asString();
        assertEquals("保留历史", call(fresh, "GET", path, null, null, 200).get("title").asString());
    }

    private String secondPassword;
    private String noticeFixture;
    @Test
    void notices() throws Exception {
        String path="admin/announcements";
        var draft=Map.of("title","系统通知","body","正文");
        call(b,"POST",path,null,draft,403);
        promote();
        noticeFixture=create(path,draft);
        String item="announcements/"+noticeFixture;
        var published=get(item);
        assertFalse(published.get("read").asBoolean());
        var first=call(b,"PUT",item+"/read",null,null,200);
        assertEquals(first,call(b,"PUT",item+"/read",null,null,200));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM announcement_read WHERE announcement_id=?",Integer.class,noticeFixture));
        assertFalse(get(item).get("read").asBoolean());
        var edited=call(a,"PATCH","admin/"+item,0,Map.of("title","修订","body","新版"),200);
        assertEquals(published.get("publishedAt"),edited.get("publishedAt"));
        assertTrue(call(b,"GET",item,null,null,200).get("read").asBoolean());
        call(a,"POST","admin/"+item+"/withdraw",1,null,200);
        call(b,"GET",item,null,null,404);
        call(b,"PUT",item+"/read",null,null,404);
        assertEquals("WITHDRAWN",get("admin/"+item).get("status").asString());
        call(a,"PATCH","admin/"+item,2,draft,409);
    }
    @Test
    void statistics() throws Exception {
        String path="statistics/me";
        assertEquals(0,get(path).get("rate").asInt());
        call(b,"GET","admin/statistics",null,null,403);
        call(a,"GET",path+"?days=8",null,null,400);
        String list=create("lists",Map.of("name","复习"));
        assertEquals(0,get(path).get("lists").get(0).get("rate").asInt());
        String task="tasks/"+create("tasks",Map.of("title","个人任务","listId",list));
        String second="tasks/"+create("tasks",Map.of("title","其他"));
        call(a,"PUT",second+"/progress",0,Map.of("progress",40),200);
        call(a,"PUT",task+"/completion",0,Map.of("completed",true),200);
        var personal=get(path);
        assertEquals(50,personal.get("rate").asInt());
        assertEquals(1,personal.get("active").asInt());
        assertEquals(100,personal.get("lists").get(0).get("rate").asInt());
        assertEquals(1,personal.get("trend").get(6).get("count").asInt());
        assertEquals(30,get(path+"?days=30").get("trend").size());
        assertEquals(0,call(b,"GET",path+"?userId="+get("me").get("id").asString(),null,null,200).get("total").asInt());
        call(a,"PUT",task+"/completion",1,Map.of("completed",false),200);
        call(a,"PUT",task+"/completion",2,Map.of("completed",true),200);
        assertEquals(1,get(path).get("trend").get(6).get("count").asInt());
        call(a,"DELETE",task,3,null,200);
        assertEquals(0,get(path).get("done").asInt());
        call(a,"POST",task+"/restore",4,null,200);
        assertEquals(1,get(path).get("done").asInt());
        var group=group(a);
        promote();
        var before=get("admin/overview");
        String gid=group.get("id").asString();
        String assigned=create("groups/"+gid+"/tasks",Map.of("title","组任务","assigneeId",group.get("leaderId").asString()));
        call(a,"PUT","tasks/"+assigned+"/completion",0,Map.of("completed",true),200);
        assertEquals(2,get(path).get("total").asInt());
        var platform=get("admin/statistics");
        assertEquals(before.get("total").asLong()+1,platform.get("total").asLong());
        var overview=get("admin/overview");
        for(String key:List.of("total","done","pending","active","rate","userCount","groupCount"))
            assertEquals(overview.get(key),platform.get(key));
        boolean found=false;
        for(var g:platform.get("groups")) if(gid.equals(g.get("id").asString())) {
            assertEquals(100,g.get("rate").asInt());
            found=true;
        }
        assertTrue(found);
    }
    /** 通过实际 HTTP 和专用库，验证上海时区跨年、暂停、档位变化和并发结算。 */
    @Test
    void focus() throws Exception {
        call(null,"GET","focus",null,null,401);
        call(a,"POST","focus/start",null,Map.of("minutes",25,"requestId",UUID.randomUUID().toString(),"userId","1"),400);
        var start=Map.of("minutes",90,"requestId",UUID.randomUUID().toString());
        call(a,"POST","focus/start",null,Map.of("minutes",1,"userId","1"),400);
        String id=call(a,"POST","focus/start",null,start,200).get("session").get("id").asString();
        String path="focus/"+id+"/";
        assertEquals(id,call(a,"POST","focus/start",null,start,200).get("session").get("id").asString());
        call(a,"POST","focus/start",null,Map.of("minutes",25,"requestId",UUID.randomUUID().toString()),409);
        call(b,"POST",path+"pause",0,null,404);
        call(a,"POST",path+"complete",0,null,409);
        clock.advance(25);
        var pause=call(a,"POST",path+"pause",0,null,200);
        assertEquals(84,pause.get("rewards").get(0).get("size").asInt());
        clock.advance(15);
        assertEquals(15*60000,get("focus").get("todayMs").asInt());
        call(a,"POST",path+"resume",0,null,409);
        call(a,"POST",path+"resume",1,null,200);
        clock.advance(50);
        var state=get("focus");
        assertEquals(3,state.get("total").asInt());
        for(var hat:state.get("rewards")) assertEquals(120,hat.get("size").asInt());
        clock.advance(20);
        try(var threads=Executors.newFixedThreadPool(2)) {
            Callable<JsonNode> complete=()->call(a,"POST",path+"complete",2,null,200);
            for(var f:threads.invokeAll(List.of(complete,complete))) {
                var result=f.get();
                assertEquals(80*60000,result.get("todayMs").asInt());
                assertEquals(15*60000,result.get("session").get("pausedMs").asInt());
                assertEquals(3,result.get("total").asInt());
                for(var hat:result.get("rewards")) assertEquals(160,hat.get("size").asInt());
            }
        }
        assertEquals(0,call(b,"GET","focus",null,null,200).get("total").asInt());
        var next=call(a,"POST","focus/start",null,Map.of("minutes",50,"requestId",UUID.randomUUID().toString()),200);
        clock.advance(12);
        var end=call(a,"POST","focus/"+next.get("session").get("id").asString()+"/end",0,null,200);
        assertEquals(3,end.get("total").asInt());
        assertEquals(2,get("focus/history").size());
        assertEquals("ENDED",end.get("session").get("state").asString());
    }

    /** 两个标签页同时创建不同请求，只有一个成功。校验提前结束、重新开始和种子持久性。 */
    @Test
    void competingFocusStarts() throws Exception {
        try(var threads=Executors.newFixedThreadPool(2)) {
            Callable<Integer> start=()->call(a,"POST","focus/start",null,
                    Map.of("minutes",50,"requestId",UUID.randomUUID().toString()),0).asInt();
            var results=threads.invokeAll(List.of(start,start));
            assertEquals(Set.of(200,409),Set.of(results.getFirst().get(),results.getLast().get()));
        }
        String path="focus/"+get("focus").get("session").get("id").asString()+"/";
        clock.advance(37);
        var end=call(a,"POST",path+"end",0,null,200);
        var first=end.get("rewards").get(0);
        assertEquals(1,end.get("total").asInt());
        assertEquals(84,first.get("size").asInt());
        call(a,"POST","focus/start",null,Map.of("minutes",50,"requestId",UUID.randomUUID().toString()),200);
        clock.advance(49);
        assertEquals(2,get("focus").get("total").asInt());
        clock.advance(1);
        var finished=get("focus");
        assertEquals(3,finished.get("total").asInt());
        assertEquals(first,finished.get("rewards").get(2));
        assertEquals(120,finished.get("rewards").get(0).get("size").asInt());
        assertEquals(0,call(b,"GET","focus/history",null,null,200).size());
    }
}
