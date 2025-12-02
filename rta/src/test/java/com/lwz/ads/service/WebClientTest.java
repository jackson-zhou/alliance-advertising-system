//package com.lwz.ads.service;
//
//import org.junit.jupiter.api.Test;
//import org.springframework.http.HttpMethod;
//import org.springframework.web.reactive.function.client.WebClient;
//
///**
// * @author liweizhou 2020/5/18
// */
//public class WebClientTest {
//
//    @Test
//    public void testWebClientGet() throws Exception{
//        WebClient.create("http://api.adlianyue.com")
//                .get()
//                .uri("/api/clickNotice?appid=d81729887aa44582ad8b893aatao88bao&cCode=QH_46cd&idfa=DE78A6F2-5DAD-4529-808F-FA7DC644000C&ua=&ip=220.191.220.245&callback=https://2020funfantasy.cn/callback?date=20200518&clickId=96e204d7ccc14f96b470da2d94923620")
//                .exchange()
//                .doOnSuccess(clientResponse -> {
//                    System.out.println(clientResponse.statusCode());
//                    System.out.println(clientResponse.bodyToMono(String.class));
//                    System.out.println(clientResponse);
//                })
//                .block();
//
//        WebClient.create()
//                .method(HttpMethod.GET)
//                .uri("http://api.adlianyue.com/api/clickNotice?appid=d81729887aa44582ad8b893aatao88bao&cCode=QH_46cd&idfa=DE78A6F2-5DAD-4529-808F-FA7DC644000C&ua=&ip=220.191.220.245&callback=https://2020funfantasy.cn/callback?date=20200518&clickId=96e204d7ccc14f96b470da2d94923620")
//                .retrieve()
//                .toEntity(String.class);
//    }
//
//}
