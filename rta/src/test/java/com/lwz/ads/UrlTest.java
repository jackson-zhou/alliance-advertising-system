package com.lwz.ads;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;

/**
 * @author liweizhou 2023/2/28
 */
public class UrlTest {

    @Test
    public void testUrl() throws Exception {

        String callback = "http://ads.inteyun.cn/callback?date=20230228&clickId=9913a4e0068f4c2bbb8b16a1529803b7";
        System.out.println(callback);

        String encode = UriUtils.encode(callback, StandardCharsets.UTF_8);
        System.out.println(encode);

        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl("http://ocpx.mktad.cn/ocpx/router/V100/monitor/media?reportType=6&dispatchCenterId=154&os=1&imei=865137057906335&ip=125.94.193.23")
                .queryParam("callbackUrl", callback)
//                .queryParam("callbackUrl", encode)
                ;
        //System.out.println(builder.encode().build().toUri());
        System.out.println(builder.build().toUriString());

        System.out.println(builder.build().encode().toUriString());


    }
    
    @Test
    public void testWyxw() throws Exception {
        // 测试URL示例，实际使用时请替换为测试环境地址
        // callback 参数中的域名应使用环境变量配置
        String testBaseUrl = System.getProperty("test.base.url", "http://localhost:8080");
        String callbackUrl = testBaseUrl + "/convert?date=20240929&reportId=test";
        String uri = "http://www.wyjianzhan.com/ex/ep/x/fzk?token=TEST_TOKEN&callback=" + java.net.URLEncoder.encode(callbackUrl, "UTF-8");
        RestTemplate restTemplate = new RestTemplate();
        ResponseEntity<String> resp = restTemplate.getForEntity(uri, String.class);
    }
    
    @Test
    public void testUserInfo() throws Exception {
        // 测试URL，实际使用时请替换为测试环境地址
        String testBaseUrl = System.getProperty("test.base.url", "http://localhost:8080");
        String uri = testBaseUrl + "/myUser.do";
        RestTemplate restTemplate = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.set("cookie","JSESSIONID=93345B8EF6172AA6FDD1454280739AE4");
        HttpEntity<Object> entity = new HttpEntity<>(headers);
        ResponseEntity<String> resp = restTemplate.exchange(uri, HttpMethod.GET, entity, String.class);
    }

}
