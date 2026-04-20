package com.example.onlinecoursesystem.service;

import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class KeywordExtractionService {

    private static final Set<String> STOPWORDS = new HashSet<>(Arrays.asList(
            "the","and","for","with","that","this","from","are","was","were","have","has","had","not","but","you",
            "to","in","on","of","by","or","as","is","a","an","it","be","at","we","they","them","their","our",
            "i","he","she","his","her","my","your","yours","me","us","its","who","which","what","when","where","why","how",
            "all","each","every","both","few","more","most","other","some","such","no","nor","only","own","same","so",
            "than","too","very","can","will","just","should","now","would","could","may","must","shall","does","did","doing",
            "null","true","false","class","public","private","protected","static","void","int","long","double","float","boolean","char","byte","short",
            "new","return","if","else","try","catch","finally","import","package","extends","implements","interface","abstract",
            "while","for","do","switch","case","break","continue","default","throw","throws","method","function","variable",
            "string","array","list","map","set","object","value","key","size","length","add","remove","get","set","put",
            "spring","boot","java","python","javascript","typescript","html","css","sql","mysql","redis","docker","kubernetes",
            "the","a","an","and","or","but","if","else","then","when","after","before","while","during","until","since",
            "very","much","many","most","some","any","few","little","big","large","small","good","bad","best","worst",
            "的","是","在","了","和","与","或","有","无","不","都","也","就","着","把","被","给","让","向","从","对","为","以","及","等","中","上","下","个","这","那","什么","怎么","如何","为什么","哪","哪个","哪些","可以","能","会","要","想","请","吗","呢","啊","吧","吗","呢","哈","哎","噢","哦","唉","诶","呀","哇","嘛","啦","噢","喂","嘿","哼","嗯","哎","哇","咯","嘛","哟","呦","呃","咦","嗨","嘻","嘿","哼","嗯","呐","喽","呗","罢了","而已","呀","哎","哦","哈","哇","嘛","啦","噢","呦","呃","咦","嗨","嘻",
            "一个","一些","一样","一定","一切","一般","一旦","一边","一方面","一块儿","一般","一起","一直","一定","一切","一天","一年","一本","一部","一件","一种","一样","一共","一起","一直","一点","多少","几个","许多","很多","有些","某些","别的","其他的","所有","全部","整个","所有","任何","每个","各个",
            "这个","那个","哪个","什么","这些","那些","这样","那样","怎样","如何","为什么","因为","所以","但是","然而","不过","只是","就是","只有","除非","如果","假如","要是","万一","无论","不管","尽管","即使","虽然","然而","但是","不过","然而","可是","然而","不过","只是","然而"
    ));

    private static final Set<String> TECH_KEYWORDS = new HashSet<>(Arrays.asList(
            "java","python","javascript","typescript","c++","c#","go","rust","ruby","php","swift","kotlin","scala","r",
            "spring","springboot","spring-boot","springboot3","springboot2","springframework","springmvc","springcloud",
            "hibernate","jpa","mybatis","mybatisplus","jdbc","dao","repository","service","controller","rest","api",
            "vue","react","angular","jquery","ajax","html","css","sass","less","bootstrap","tailwind","webpack","vite",
            "node","nodejs","express","koa","nest","next","nuxt","ssr","spa","前后端分离",
            "mysql","postgresql","oracle","mongodb","redis","elasticsearch","memcached","sqlite","sqlserver","db",
            "docker","kubernetes","k8s","jenkins","gitlab","github","cicd","ci/cd","devops","jenkins","maven","gradle",
            "tomcat","jetty","nginx","apache","iis","负载均衡","集群","分布式","微服务","服务治理","熔断","限流","降级",
            "jwt","oauth","oauth2","sso","cas","shiro","springsecurity","security","登录","认证","授权","权限","RBAC","ACL",
            "http","https","tcp","udp","websocket","socket","dns","cdn","dns","负载","","消息缓存","队列","rabbitmq","kafka",
            "rocketmq","activemq","zookeeper","eureka","nacos","consul","zookeeper","注册中心","配置中心","服务发现",
            "thread","线程","进程","并发","并行","锁","volatile","synchronized","lock","threadpool","线程池","executor",
            "jvm","gc","garbage","堆","栈","内存","oom","内存泄漏","性能优化","jvm调优","gc调优",
            "algorithm","算法","数据结构","array","list","linkedlist","hashmap","hashset","tree","graph","堆","栈","队列","链表","数组","哈希","红黑树","b+树","跳表",
            "design","设计模式","单例","工厂","抽象工厂","建造者","原型","适配器","桥接","装饰器","外观","代理","迭代器","观察者","策略","模板方法","命令","责任链","状态","备忘录","访问者","中介者","解释器",
            "restful","rest","graphql","grpc","thrift","protobuf","webservice","soap","xml","json","yaml","toml",
            "test","测试","junit","testng","mock","stub","spy","单元测试","集成测试","端到端测试","e2e","自动化测试","性能测试","压力测试","负载测试",
            "exception","exception","error","错误","异常","try","catch","throw","throws","finally","runtimeexception",
            "logging","log","slf4j","logback","log4j","日志","debug","info","warn","error","fatal",
            "i18n","l10n","国际化","本地化","多语言","国际化","字符编码","utf-8","gbk","unicode","ascii",
            "file","io","stream","文件","输入输出","流","reader","writer","inputstream","outputstream","buffered","fileupload","下载","上传",
            "network","network","socket","http","https","tcp","udp","websocket","socket编程","网络编程","http请求","网络请求",
            "security","安全","xss","csrf","sql注入","注入攻击","加密","解密","md5","sha","aes","rsa","des","对称加密","非对称加密","数字签名","证书","ssl","tls","https",
            "orm","对象关系映射","entity","实体","pojo","dto","vo","bo","po","dao","mapper","jpa","hibernate","mybatis",
            "mvc","model","view","controller","视图","模型","控制器","三层架构","分层架构","controller","service","dao","repository",
            "cloud","云原生","云","aws","azure","aliyun","腾讯云","华为云","云计算","serverless","faas","baas","paas","iaas","saas",
            "bigdata","大数据","hadoop","spark","flink","hive","hbase","kafka","storm","flume","etl","数据仓库","数据湖","数据分析","数据挖掘",
            "ai","人工智能","machine","learning","ml","深度学习","deep","learning","dl","神经网络","neural","network","cnn","rnn","lstm","transformer","gpt","llm","大语言模型","aigc","chatgpt",
            "blockchain","区块链","bitcoin","以太坊","ethereum","solidity","智能合约","web3","nft","defi","dao",
            "mobile","移动开发","android","ios","flutter","reactnative","uniapp","小程序","公众号","h5","移动端","响应式",
            "frontend","前端","后端","backend","fullstack","全栈","frontend","backend","devops","sre","运维","dba","数据库管理员"
    ));

    private static final Pattern NON_WORD = Pattern.compile("[^\\p{L}\\p{Nd}]+");

    public List<String> extractTopKeywords(String content, int limit) {
        if (content == null || content.isEmpty()) return Collections.emptyList();
        
        String normalized = Normalizer.normalize(content, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        String[] tokens = NON_WORD.split(normalized);
        
        Map<String, Integer> freq = new HashMap<>();
        Map<String, Integer> length = new HashMap<>();
        
        for (String t : tokens) {
            if (t.length() < 2) continue;
            if (STOPWORDS.contains(t)) continue;
            if (isNumeric(t)) continue;
            
            freq.put(t, freq.getOrDefault(t, 0) + 1);
            length.put(t, t.length());
        }
        
        return freq.entrySet().stream()
                .map(e -> {
                    String word = e.getKey();
                    int count = e.getValue();
                    int wordLength = length.get(word);
                    
                    double score = count;
                    
                    if (TECH_KEYWORDS.contains(word)) {
                        score *= 3.0;
                    }
                    
                    if (wordLength >= 4) {
                        score *= 1.5;
                    }
                    if (wordLength >= 6) {
                        score *= 1.3;
                    }
                    
                    if (count >= 3) {
                        score *= 1.5;
                    }
                    if (count >= 5) {
                        score *= 1.3;
                    }
                    
                    return new AbstractMap.SimpleEntry<>(word, score);
                })
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .distinct()
                .limit(limit)
                .collect(Collectors.toList());
    }

    private boolean isNumeric(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) return false;
        }
        return true;
    }
}
