# openrta对接文档V2.13

## 1、前提说明
1. 请按照业务需求的需要对接rta(参竟)接口、track(点击上报)接口
2. 文档中有详细的联调参数，按照该参数即可自助完成接口联调
3. 联调通过后，可联系运营和技术索要正式的channelId、域名、秘钥、rtaId、pid等信息
    - 其中channelId、域名、秘钥一般是不会变化的
    - rtaId、pid需要作成可配置的

## 2、文档变更历史

| 时间 | 内容 | 版本 |
| --- | --- | --- |
| 20210902 | 创建 | V2.0 |
| 20210909 | 添加性能说明和联调说明 | V2.1 |
| 20210914 | 兼容idfaMd5和oaidMd5 | V2.2 |
| 20211208 | 特别说明技术渠道channlId | V2.3 |
| 20220510 | 添加biz参数，以支持sedru | V2.4 |
| 20220620 | 添加验签能力 | V2.5 |
| 20220710 | 添加deepBiz参数，以支持深度、付费回传 | V2.7 |
| 20220810 | 添加needEvent参数，可自由指定是否需要回传event字段 | V2.8 |
| 20220905 | 联调优化 | V2.9 |
| 20221010 | 补充字段 | V2.10 |
| 20230323 | 补充callback说明 | V2.12 |

## 3、接口

### 3.1、域名
- 联调地址：https://pre-youku-dsp.youku.com
- 联调通过后，请找技术同学要生产环境地址

### 3.2、bid接口
根据设备信息，获取命中的rtaId列表

#### 3.2.1、请求格式
- POST
- Content-Type为application/octet-stream

#### 3.2.2、请求地址
/openv2/bid

#### 3.2.3、open_bid_v2.proto文件
```java
syntax = "proto2";
package xxx;

// 设备类型
enum OSType {
    IOS = 1; // ios
    ANDROID = 2; // android
}

message Request {
    required string request_id = 1; // 请求ID，标识每次请求，请确保每次请求唯一
    required int32 channel_id = 2; // 渠道id(请找技术侧同学分配)
    required OSType os_type = 3; // 设备类型
    optional string idfa = 4; // idfa原值(OSType为IOS时，idfa、idfa_md5至少必传其一)
    optional string imei_md5 = 5; // imei的md5值(OSType为ANDROID时，imei_md5、oaid、oaid_md5至少必传其一)
    optional string oaid = 6; // oaid原值(OSType为ANDROID时，imei_md5、oaid、oaid_md5至少必传其一)
    optional int32 test = 7; // 0:非测试 1:测试
    optional string idfa_md5 = 8; // idfa的md5值(OSType为IOS时，idfa、idfa_md5至少必传其一)
    optional string oaid_md5 = 9; // oaid的md5值(OSType为ANDROID时，imei_md5、oaid、oaid_md5至少必传其一)
    optional int64 request_time = 10; // 请求时间毫秒
    optional string sign = 11; // 验签sign
}

message Response {
    optional string request_id = 1; // 请求ID，与Request中的bid相同
    required int32 ret = 2; // 0正常 1异常
    optional string msg = 3; // 错误原因(ret为1时，会有)
    repeated string rta_ids = 4; // 本次请求最终可以参与竞价的广告ID列表
}
```

#### 3.2.4、调用示例
仅做示例，对接同学请根据自己的规范和编码习惯做调整
```java
import com.google.protobuf.InvalidProtocolBufferException;
import com.googlecode.protobuf.format.JsonFormat;
import com.youku.dsp.service.bo.proto.OpenBidV2;
import com.youku.dsp.service.utils.Md5Utils;
import org.apache.commons.lang.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class BidMain2 {
    private static RestTemplate restTemplate = new RestTemplate();

    public static void main(String[] args) throws InvalidProtocolBufferException {
        String host = "http://pre-youku-dsp.youku.com/";
        String oaid = "";
        String oaidMd5 = "";
        String imeiMd5 = "555cc8293bda4e439ec2d64ecf1fe776";
        String idfa = "";
        String idfaMd5 = "";
        Long requestTime = System.currentTimeMillis();
        String requestId = "rx2P8IZEFjNJ3ugtAvXBm5ozRqCMyh4D";
        String secretKey = "ed63004f911a475f8b63dea717f414ea";

        // 构建验签字符串
        StringBuilder sb = new StringBuilder();
        if (StringUtils.isNotBlank(oaid)) {
            sb.append(oaid);
            if (StringUtils.isNotBlank(oaidMd5)) {
                sb.append(oaidMd5);
                if (StringUtils.isNotBlank(imeiMd5)) {
                    sb.append(imeiMd5);
                }
            }
        }
        if (StringUtils.isNotBlank(idfa)) {
            sb.append(idfa);
            if (StringUtils.isNotBlank(idfaMd5)) {
                sb.append(idfaMd5);
                sb.append(requestTime);
                sb.append(requestId);
                sb.append(secretKey);
                String str = null;
                try {
                    str = URLEncoder.encode(sb.toString(), StandardCharsets.UTF_8.name());
                } catch (UnsupportedEncodingException e) {
                    System.out.println("error");
                    return;
                }
                // 获取签名
                String newSign = Md5Utils.md5(str);

                HttpHeaders headers = new HttpHeaders();
                // 发起请求
                // 2进制流协议
                headers.add("Content-Type", "application/octet-stream");
                OpenBidV2.Request request = OpenBidV2.Request.newBuilder()
                        // 301位测试渠道，发版时注意替换
                        .setChannelId(301)
                        .setOsType(OpenBidV2.OSType.ANDROID)
                        // 555cc8293bda4e439ec2d64ecf1fe776 是一个新设备id
                        .setImeiMd5(imeiMd5)
                        .setRequestTime(requestTime)
                        .setRequestId(requestId)
                        .setSign(newSign)
                        .setTest(0)
                        .build();
                System.out.println("request:" + new JsonFormat().printToString(request));
                // request:{"request_id": "rx2P8IZEFjNJ3ugtAvXBm5ozRqCMyh4D","channel_id": 301,"os_type": "ANDROID","imei_md5": "555cc8293bda4e439ec2d64ecf1fe776","test": 0}
                RequestEntity<byte[]> requestEntity = new RequestEntity<>(request.toByteArray(), headers, HttpMethod.POST, URI.create(host + "openv2/bid"));
                ResponseEntity<byte[]> responseEntity = restTemplate.exchange(requestEntity, byte[].class);
                OpenBidV2.Response response = OpenBidV2.Response.parseFrom(responseEntity.getBody());
                System.out.println("response:" + new JsonFormat().printToString(response));
                // response:{"request_id": "rx2P8IZEFjNJ3ugtAvXBm5ozRqCMyh4D","ret": 0,"rta_ids": ["301001"]}
            }
        }
    }
}
```
为快速调通，可以使用示例中的参数和值

### 3.3、track接口
用于上报点击、即点击监测（注意拉新和拉活参数的区别）
注意：不要将曝光的量请求过来，这边一般只需要点击事件，可以找我们运营和技术同学确认

#### 3.3.1、请求格式
GET

#### 3.3.2、请求地址
/openv2/track

#### 3.3.3、请求参数说明

| 序号 | 字段 | 类型 | 是否必填 | 备注 |
| --- | --- | --- | --- | --- |
| 1 | requestId | String | 是 | 请求ID，为便于追踪链路，需要与3.2中bid接口Request中的request_id一致 |
| 2 | pid | String | target为2(拉新)必填，为1时要为空 | pid，不传是拉活、传是拉新(请找运营同学分配) |
| 3 | channelId | Integer | 是 | 技术渠道id(一般是一个3位数字，请找技术侧同学分配，非摩天轮channelId) |
| 4 | osType | Integer | 是 | 设备类型 1-ios 2-android |
| 5 | idfa | String | OSType为IOS时，idfa、idfaMd5至少必传其一 | idfa原值 |
| 6 | imeiMd5 | String | OSType为ANDROID时，imeiMd5、oaid、oaidMd5至少必传其一 | imei的md5值 |
| 7 | oaid | String | OSType为ANDROID时，imeiMd5、oaid、oaidMd5至少必传其一 | oaid原值 |
| 8 | ip | String | 是 | 媒体投放系统获取的用户终端的公共IPV4地址 |
| 9 | userAgent | String | 否 | 用户代理(user_agent) |
| 10 | callback | String | 是 | 完整的转化回传url，encode编码，仅支持get请求(需要帮回传的必要的参数信息请自行追加在url后边，如target等) |
| 11 | target | Integer | 是 | 目标 1-拉活 2-拉新 |
| 12 | rtaId | String | 是 | 用户点击广告位对应的rta_id |
| 13 | groupId | String | 否 | 广告组 ID |
| 14 | adId | String | 否 | 广告计划 ID |
| 15 | creativeId | String | 否 | 广告创意 ID |
| 16 | idfaMd5 | String | OSType为IOS时，idfa、idfaMd5至少必传其一 | idfa的md5值 |
| 17 | oaidMd5 | String | OSType为ANDROID时，imeiMd5、oaid、oaidMd5至少必传其一 | oaid的md5值 |
| 18 | biz | String | 否 | 可选参数有<br>DAU(拉活回传)<br>NU(拉新回传，必须指定pid)<br>SED_RU(sedRu回传，必须指定pid)<br>NU_SED_RU(nu&sedRu同时回传，需指定pid) |
| 19 | deepBiz | String | 否 | REMAIN1D(次留深度回传)<br>PAY1D(当日付费)<br>PAY1D_REMAIN1D(次留&付费都回传) |
| 20 | sign | String | 是 | 验签秘钥 |
| 21 | needEvent | String | 否 | 是否回传event 1-是 |
| 22 | requestTime | Long | 是 | 毫秒时间戳 |

#### 3.3.4、响应参数说明

| 序号 | 字段 | 格式 | 是否必填 | 备注 |
| --- | --- | --- | --- | --- |
| 1 | requestId | String | 是 | 请求ID(与Request中的request_id一致) |
| 2 | ret | Integer | 是 | 请求结果 0-正常 1-异常 |
| 3 | msg | String | 否 | 错误原因(ret为0时，会有) |

#### 3.3.5、调用示例
- 拉新链路（注意：target为2且有pid参数）
```
http://pre-youku-dsp.youku.com/openv2/track?requestId=XXX&pid=XXX&channelId=XXX&osType=2&imeiMd5=XXX&ip=127.0.0.1&callback=callback&target=2&requestTime=1656317421432&sign=928bced8be80b37f2b8acb7381f8bc83
```
- 拉活链路（注意：target为1且没有pid）
```
http://pre-youku-dsp.youku.com/openv2/track?requestId=XXX&channelId=XXX&osType=2&imeiMd5=XXX&ip=127.0.0.1&callback=callback&target=1&requestTime=1656317421432&sign=928bced8be80b37f2b8acb7381f8bc83
```
- 结果示例
```java
{
"requestId": "XXX",
"ret": 0,
"msg": null
}
```

### 3.4、callback转化回传
要求：callback回调地址，响应中需要加上一些简要的信息，例如可以返回字符串success或error等，没有信息会按照错误处理

1. 当有点击上报，且优酷侧感知到转化时，会调用track接口中的callback地址完成转化回传
2. 如果needEvent=1，会在callback地址中追加event字段，对接方可使用该字段，区分不同类型的转化事件，但只会回传biz和deepBiz指定的类型

具体的事件有：

| event值 | 注释 |
| --- | --- |
| DAU | 首活 |
| NU | 新用户 |
| SED_RU | 回流 |
| REMAIN1D | 次留 |
| PAY1D | 当日付费 |

示例：
如原始callback地址为：
https://xxxx?requestId=17561b2e-4b80-4683-8bdf-8f68be6a22fc

追加后的实际回调callback地址为：
https://xxxx?requestId=17561b2e-4b80-4683-8bdf-8f68be6a22fc&event=NU

## 4、性能说明
- bid接口调用qps针对每个渠道限制5000，响应时间一般不会超过30毫秒，要设置超时时间请至少大于50毫秒
- callback转化回传接口由track调用方提供，也请注意性能，保证响应时间在80毫秒内
- 注意：可以使用长链接请求，但链接池要设置多条，不可只有一条，否则可能会触发单机限流，导致请求无效

## 5、联调说明
1. bid和track接口自行调试即可，建议使用使用文档中给到的参数，可快速完成联调过程
2. callback接口联调说明：
请在做track接口上报时，传以下参数，我方会在5分钟内自动完成callback接口的回调（前提是track接口上报成功）

自动回调callback所需上报的参数的值

| channelId | 301 |
| --- | --- |
| imei | 555cc8293bda4e439ec2d64ecf1fe776 |
| oaid | 666cc8293bda4e439ec2d64ecf1fe776 |

imei和oaid满足其一即可

## 6、关于验签sign值
参见bid接口调用示例（bid和track接口验签逻辑相同）
1. 将（oaid、oaidMd5、imeiMd5、idfa、idfaMd5）中不为空的值按顺序拼接，然后再拼接requestTime、requestId、secretKey得到字符串a
2. 将a经URLEncoder.encode编码（utf-8）得到字符串b
3. 获取b的md5值即为sign值

其中secretKey具体值找我方运营或技术同学分配

## 7、上线检查说明
联调成功后，请确认channelId、secretKey以及域名为正式值，而不是本文档中