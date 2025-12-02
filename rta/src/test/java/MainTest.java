import com.lwz.ads.service.impl.ClickRecordServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.ResponseEntity;
import org.springframework.util.DigestUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainTest {

    public static void main(String[] args) {
        Pattern pattern = Pattern.compile("\\{[a-zA-Z0-9]+\\}");
        String uri = "http://114.55.179.27:9999/adapi/interface/cgad/?cpid=61&adid=300&idfa={idfa}&ip={ip}&callbackurl={callbackurl}";
        Matcher matcher = pattern.matcher(uri);
        while (matcher.find()) {
            System.out.println(matcher.group());
        }

        Pattern param_pattern = Pattern.compile("^\\{[a-zA-Z0-9]+\\}$");
        UriComponents adUri = UriComponentsBuilder.fromHttpUrl(uri).build();
        adUri.getQueryParams().forEach((key, list) -> {
            if (list != null && list.size() == 1) {
                String value = list.get(0);
                System.out.println(key + " " + value + " " + param_pattern.matcher(value).matches());
            }
        });
    }

    @Test
    public void testMd5() throws Exception{
        System.out.println(DigestUtils.md5DigestAsHex("Aa123".getBytes()));
    }
    
    @Test
    public void testUrlParam() throws Exception{
        UriComponents url = UriComponentsBuilder.fromHttpUrl("http://localhost:9999/test")
                .queryParam("url1", "http://localhost:9999/callback?clickId=1111&date=20200210")
                .queryParam("url2", "http://localhost:9999/callback?clickId=1111&date=20200210")
                .encode()
                .build();
        RestTemplate restTemplate = new RestTemplate();
        ResponseEntity<String> resp = restTemplate.getForEntity(url.toUri(), String.class);
        System.out.println(resp);
    }

    @Test
    public void testUrlValid() throws Exception{
        String url = "https:/c.adtest.cn/api2/click?ip={ip}&imei={imei}&idfa={idfa}&caid={caid}&oaid={oaid}&aaid={aaid}&oaid_md5={oaid_md5}&idfa_md5={idfa_md5}&caid_md5={caid_md5}&android_id={android_id}&android_id_md5={android_id_md5}&reqid={req_id}&ua={ua}&ts={ts}&os={os}&model={model}&callback={callback}&developer_id=6b30ee0ba4d04ffb&aid=49426&sid=316050&redirect=false&conv_ext=Ego2MjcyOTE2Njc3GAEgAirdA2h0dHBzOi8vYXBpLnhpbWFsYXlhLmNvbS9ncm93dGgvZmVlZGJhY2svd2FuZ3lpemhpeHVhbi8xL2NvbGxlY3Q_eGltYV9VQT1fX3VhX18meGltYV9hbmRyb2lkSWQ9X19hbmRyb2lkX2lkX18meGltYV9pcD1fX2lwX18meGltYV9tYWM9X19tYWNfXyZ4aW1hX2ltZWk9X19pbWVpX18meGltYV9vYWlkPV9fb2FpZF9fJnhpbWFfaWRmYV9tZDU9X19pZGZhX21kNV9fJnhpbWFfY2FtcGFpZ25JZD1fX2NhbXBhaWduX2lkX18meGltYV9jYWlkPV9fY2FpZF9tZDVfXyZ4aW1hX2lkZmE9X19pZGZhX18meGltYV9PUz1fX29zX18meGltYV90eXBlPXh4bCZ4aW1hX2NpZD1fX2NvbnRlbnRfaWRfXyZ4aW1hX29haWRfbWQ1PV9fb2FpZF9tZDVfXyZ4aW1hX2FpZD1fX2dyb3VwX2lkX18mcmVxdWVzdF9pZD1fX3JlcV9pZF9fJnhpbWFfdHM9X190c19fJnhpbWFfY2FsbGJhY2tVcmw9X19jb252X18meGltYV9hZ2VudD13YW5neWlfMzE2MDUwX2h1bnRvdTI9aHR0cHM6Ly9hcGsuY29zLnR4LnhtY2RuLmNvbS9zdGFibGUvZHNwLXdhbmd5aS0xX3hpbWFsYXlhLmFwazoWCJKCA1iSpRNg26lIaILCigNw1cGbDA";
        UriComponentsBuilder.fromHttpUrl(url);
    }

    @Test
    public void testUrl() throws Exception{
        UriComponents url = UriComponentsBuilder.fromHttpUrl("http://localhost:9999/test")
                .queryParam("url1", "http://localhost:9999/callback?clickId=1111&date=20200210")
                .queryParam("url2", "http://localhost:9999/callback?clickId=1111&date=20200210")
                .encode()
                .build();
        System.out.println(url.toUriString());
    }

    @Test
    public void testRedisLua() throws Exception {
        StringRedisTemplate redisTemplate = new StringRedisTemplate();
        LettuceConnectionFactory connectionFactory = new LettuceConnectionFactory();
        connectionFactory.afterPropertiesSet();
        redisTemplate.setConnectionFactory(connectionFactory);
        redisTemplate.afterPropertiesSet();
        Long i = decrKey(redisTemplate, "test_lwz", String.valueOf(1));
        System.out.println(i);
    }

    private Long decrKey(StringRedisTemplate redis, String key, String count) {
        DefaultRedisScript<Long> redisScript = new DefaultRedisScript();
        redisScript.setScriptText(ClickRecordServiceImpl.DECR_LUA);
        redisScript.setResultType(Long.class);
        return redis.execute(redisScript, Arrays.asList(key), count);
    }

}
