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
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
class TaskIT {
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
        call(null,"POST","register",null,Map.of("username",name,"email",name+"@example.invalid","password",password),201);
        names.add(name);
        return call(null,"POST","login",null,Map.of("username",name,"password",password),200).get("accessToken").asString();
    }
    @AfterEach
    void cleanup() {
        for (String group : testGroups) {
            db.update("DELETE FROM study_task WHERE group_id=?",group);
            db.update("DELETE FROM group_member WHERE group_id=?",group);
            db.update("DELETE FROM study_group WHERE id=?",group);
        }
        for (String name : names) {
            Long uid = db.queryForObject("SELECT id FROM app_user WHERE username=? AND email=?",Long.class,name,name+"@example.invalid");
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
}
