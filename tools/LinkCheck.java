import io.github.kuohsuanlo.lazycontainer.LazyContainerTransformer;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;

/**
 * 版本閘門的離線版:template 用到的每一個 NMS 成員,在指定的 server jar 上是否都存在。
 * 用的就是 agent 開機時跑的那一段({@code LazyContainerTransformer.linkProblems}),不另寫一份判斷。
 *
 * <pre>java -cp tools-out:&lt;asm&gt;:target/classes:template-out LinkCheck &lt;server.jar&gt;</pre>
 * 退出碼:0=相容、1=不相容、2=讀不到。
 */
public final class LinkCheck {

    private LinkCheck() {
    }

    public static void main(String[] args) throws Exception {
        URL jar = Path.of(args[0]).toUri().toURL();
        try (URLClassLoader loader = new URLClassLoader(new URL[]{jar}, ClassLoader.getPlatformClassLoader())) {
            List<String> bad = new LazyContainerTransformer().linkProblems(loader);
            if (bad == null) {
                System.out.println("LINKCHECK 讀不到 server 類別:" + args[0]);
                System.exit(2);
            }
            bad.forEach(b -> System.out.println("  缺 " + b));
            System.out.println("LINKCHECK 缺 " + bad.size() + " 項");
            System.exit(bad.isEmpty() ? 0 : 1);
        }
    }
}
