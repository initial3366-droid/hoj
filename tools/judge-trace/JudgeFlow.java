import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.io.IOException;
import org.apache.catalina.startup.Tomcat;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.data.redis.core.*;
import org.springframework.web.client.RestTemplate;
import top.hcode.hoj.controller.JudgeController;
import top.hcode.hoj.config.RestTemplateConfig;
import top.hcode.hoj.judge.*;
import top.hcode.hoj.judge.self.*;
import top.hcode.hoj.pojo.entity.judge.*;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.service.impl.JudgeServiceImpl;
import top.hcode.hoj.utils.RedisUtils;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;

// Loopback Spring MVC integration fixture. No external services or credentials.
@EnableWebMvc
public class JudgeFlow {
    static final AtomicInteger executions = new AtomicInteger();
    static final Map<Long,Integer> states = new ConcurrentHashMap<>();
    static final CountDownLatch released = new CountDownLatch(3);
    static final AtomicInteger releases = new AtomicInteger();
    static final AtomicInteger guarded = new AtomicInteger();
    static void set(Object obj, String name, Object value) throws Exception {
        Field f = obj.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(obj, value);
    }

    interface Handler { Object run(String method, Object[] args); }
    static Object adapter(Class<?> type, Handler handler) {
        return Proxy.newProxyInstance(type.getClassLoader(), new Class[]{type},
                (obj,m,args) -> handler.run(m.getName(), args));
    }

    public JudgeController controller() throws Exception {
        JudgeController controller = new JudgeController();
        JudgeServiceImpl service = new JudgeServiceImpl();
        set(controller,"judgeToken","fixture-private");
        set(controller,"judgeService",service);
        set(service,"name","loopback");
        set(service,"problemEntityService",new top.hcode.hoj.dao.ProblemEntityService() {
            @Override public Problem getOne(Wrapper<Problem> w) { return new Problem(); }
        });
        set(service,"judgeEntityService",new top.hcode.hoj.dao.JudgeEntityService() {
            @Override public boolean update(Wrapper<Judge> w) { return true; }
            @Override public boolean updateById(Judge j) {
                states.put(j.getSubmitId(),j.getStatus());
                return true;
            }
        });
        set(service,"judgeContext",new JudgeContext() {
            public Judge Judge(Problem p, Judge j) {
                executions.incrementAndGet();
                return j.setStatus(0);
            }
            public void updateOtherTable(Long id,Integer status,Long cid,String uid,Long pid,Long gid,Integer score,Integer time) {}
        });
        return controller;
    }

    public static void main(String[] args) {
        try { run(); System.exit(0); }
        catch (Throwable e) { e.printStackTrace(); System.exit(1); }
    }

    static void run() throws Exception {
        Tomcat tomcat = new Tomcat();
        tomcat.setPort(0);
        tomcat.getConnector().setProperty("address","127.0.0.1");
        org.apache.catalina.Context ctx = tomcat.addContext("", System.getProperty("user.dir"));
        AnnotationConfigWebApplicationContext spring = new AnnotationConfigWebApplicationContext();
        spring.register(JudgeFlow.class);
        JudgeController endpoint = new JudgeFlow().controller();
        spring.addBeanFactoryPostProcessor(factory -> factory.registerSingleton("controller",endpoint));
        Tomcat.addServlet(ctx,"mvc",new DispatcherServlet(spring)).setLoadOnStartup(1);
        ctx.addServletMappingDecoded("/","mvc");
        tomcat.start();
        String url = "127.0.0.1:" + tomcat.getConnector().getLocalPort();
        RestTemplateConfig config = new RestTemplateConfig();
        RestTemplate client = config.restTemplate(config.simpleClientHttpRequestFactory());
        client.getInterceptors().add((request,body,chain) -> {
            org.springframework.http.client.ClientHttpResponse response = chain.execute(request,body);
            if (new String(body,"UTF-8").contains("\"submitId\":103")) {
                response.close();
                throw new IOException("simulated lost response");
            }
            return response;
        });
        Dispatcher dispatcher = new Dispatcher();
        set(dispatcher,"restTemplate",client);
        set(dispatcher,"chooseUtils",new ChooseUtils() {
            AtomicInteger calls = new AtomicInteger();
            public JudgeServer chooseServer(Boolean remote) {
                return calls.getAndIncrement()==0 ? null : new JudgeServer().setId(1).setUrl(url);
            }
        });
        set(dispatcher,"judgeServerEntityService",new top.hcode.hoj.dao.judge.JudgeServerEntityService() {
            @Override public boolean update(Wrapper<JudgeServer> w) {
                releases.incrementAndGet();
                released.countDown();
                return true;
            }
        });
        var db = new top.hcode.hoj.dao.judge.JudgeEntityService() {
            @Override public Judge getById(java.io.Serializable key) {
                Long id=(Long)key;
                return new Judge().setSubmitId(id).setCid(0L).setUid("fixture").setPid(1L)
                        .setCode("private-source-sentinel").setStatus(states.get(id));
            }
            @Override public boolean update(Wrapper<Judge> wrapper) {
                UpdateWrapper<?> w=(UpdateWrapper<?>)wrapper;
                String where=w.getSqlSegment();
                if (!where.contains("submit_id =") || !where.contains("status =")) throw new AssertionError(where);
                Collection<Object> params=w.getParamNameValuePairs().values();
                if (!params.contains(5)) throw new AssertionError(where);
                guarded.incrementAndGet();
                return states.replace(params.contains(102L) ? 102L : 103L,5,params.contains(4) ? 4 : 10);
            }
        };
        set(dispatcher,"judgeEntityService",db);
        Map<String,Deque<Object>> queues = new HashMap<>();
        RedisUtils redis = new RedisUtils();
        redis.setRedisTemplate(new RedisTemplate<String,Object>() {
            public ListOperations<String,Object> opsForList() {
                return (ListOperations<String,Object>)adapter(ListOperations.class,(m,a) -> {
                    Deque<Object> q=queues.computeIfAbsent((String)a[0],k->new ArrayDeque<>());
                    if ("leftPush".equals(m)) { q.push(a[1]); return (long)q.size(); }
                    if (!"rightPop".equals(m) || a.length!=1) throw new AssertionError(m);
                    return q.pollLast();
                });
            }
        });
        JudgeReceiver receiver=new JudgeReceiver();
        set(receiver,"dispatcher",dispatcher);
        set(receiver,"judgeEntityService",db);
        set(receiver,"redisUtils",redis);
        JudgeDispatcher sender = new JudgeDispatcher();
        set(sender,"redisUtils",redis);
        set(sender,"tasks",new top.hcode.hoj.submission.JudgeTasks(null,null,null,null));
        set(sender,"judgeReceiver",receiver);
        for (long id=101;id<=104;id++) {
            states.put(id,id==104 ? -4 : 5);
            set(sender,"judgeToken",id==102 ? "invalid" : "fixture-private");
            sender.sendTask(id,1L,id==102);
        }
        if (!released.await(15,TimeUnit.SECONDS)) throw new AssertionError("slots not released");
        Thread.sleep(2300);
        if ((states.get(101L)!=0 || states.get(102L)!=4 ||
                states.get(103L)!=0 || states.get(104L)!=-4 || releases.get()!=3 ||
                executions.get()!=2 || guarded.get()!=2)) throw new AssertionError(states+" releases="+releases+" guarded="+guarded);
        System.out.println("PASS success rejected lost_response cancelled executions=2 releases=3");
        tomcat.stop();
    }
}
