package io.github.virgooooox.pushawake;
import android.content.SharedPreferences;
import android.content.Intent;
import java.lang.reflect.Proxy;
import java.util.*;
public class PolicyTest {
    static SharedPreferences prefs(Map<String,Object> map) {
        return (SharedPreferences) Proxy.newProxyInstance(PolicyTest.class.getClassLoader(),
            new Class[]{SharedPreferences.class}, (proxy, method, args) -> {
                if (method.getName().equals("getStringSet") || method.getName().equals("getBoolean"))
                    return map.getOrDefault(args[0],args[1]);
                throw new UnsupportedOperationException(method.getName());
            });
    }
    static void check(boolean b,String name){if(!b)throw new AssertionError(name);System.out.println("PASS "+name);}
    public static void main(String[] args){
        String chat="com.openai.chatgpt", app="com.example.app";
        check(Policy.wake(prefs(Map.of()),chat),"default wake");
        check(Policy.immediate(prefs(Map.of()),chat),"default immediate");
        check(!Policy.wake(prefs(Map.of()),app),"unselected");
        check(!Policy.immediate(prefs(Map.of(Policy.WAKE,Set.of(),Policy.NOW,Set.of(chat))),chat),"immediate subset");
        check(Policy.wake(prefs(Map.of(Policy.WAKE,Set.of(app),Policy.NOW,Set.of())),app),"wake only");
        check(!Policy.immediate(prefs(Map.of(Policy.WAKE,Set.of(app),Policy.NOW,Set.of())),app),"wake only no bypass");
        check(Policy.immediate(prefs(Map.of(Policy.WAKE,Set.of(app),Policy.NOW,Set.of(app))),app),"both enabled");
        check(!Policy.wake(null,chat)&&!Policy.immediate(null,chat),"missing config falls back");
        check(!Policy.immediate(prefs(Map.of(Policy.WAKE,"bad")),chat),"invalid config falls back");
        check(!Policy.monitor(prefs(Map.of())), "diagnostics default off");
        check(!Policy.monitor(prefs(Map.of(Policy.MONITOR,false))), "diagnostics off");
        check(Policy.monitor(prefs(Map.of(Policy.MONITOR,true))), "explicit debug diagnostic opt-in");
        check(GmsVersion.supports(264531035L)&&!GmsVersion.supports(264531036L),"exact version");
        testStoppedDelivery();
    }
    private static void testStoppedDelivery() {
        String app="com.example.app", other="com.example.other";
        int flags=Intent.FLAG_EXCLUDE_STOPPED_PACKAGES | Intent.FLAG_RECEIVER_FOREGROUND;
        int expected=flags | Intent.FLAG_INCLUDE_STOPPED_PACKAGES;
        int uid=10042;
        var optIn=prefs(Map.of(Policy.WAKE, Set.of(app,other), Policy.STOPPED, Set.of(app)));
        check(Policy.deliveryFlags(optIn, Policy.RECEIVE, Policy.GMS, uid,uid,app,null,flags)==expected,
                "stopped opt-in preserves other flags without immediate");
        check(Policy.deliveryFlags(optIn, Policy.RECEIVE, Policy.GMS, uid,uid,null,app,flags)==expected,
                "explicit component");
        check(Policy.deliveryFlags(optIn, Policy.RECEIVE, Policy.GMS, uid,uid,app,app,expected)==expected,
                "idempotent flags");
        check(Policy.deliveryFlags(optIn, Policy.RECEIVE, Policy.GMS, uid,uid,other,null,flags)==flags,
                "wake alone does not change stopped delivery");
        check(Policy.deliveryFlags(optIn, Policy.RECEIVE, Policy.GMS, uid,uid,other,app,flags)==flags,
                "conflicting target");
        check(Policy.deliveryFlags(optIn, Policy.RECEIVE, Policy.GMS, uid,uid,null,null,flags)==flags,
                "implicit broadcast");
        check(Policy.deliveryFlags(optIn, "other", Policy.GMS, uid,uid,app,null,flags)==flags,
                "other action");
        check(Policy.deliveryFlags(optIn, Policy.RECEIVE, other, uid,uid,app,null,flags)==flags,
                "other sender");
        check(Policy.deliveryFlags(optIn, Policy.RECEIVE, Policy.GMS, uid,uid+1,app,null,flags)==flags,
                "mismatched caller uid");
        check(Policy.deliveryFlags(optIn, Policy.RECEIVE, Policy.GMS, -1,-1,app,null,flags)==flags,
                "unknown uid");
        for (SharedPreferences p : Arrays.asList(null, prefs(Map.of(Policy.STOPPED, Set.of(app))),
                prefs(Map.of(Policy.WAKE, Set.of(app), Policy.NOW, Set.of(app))),
                prefs(Map.of(Policy.WAKE, Set.of(app), Policy.STOPPED, "bad")))) {
            check(Policy.deliveryFlags(p, Policy.RECEIVE, Policy.GMS, uid,uid,app,null,flags)==flags,
                    "missing, stale, default or invalid stopped config");
        }
    }
}
