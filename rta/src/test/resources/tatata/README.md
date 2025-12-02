# Tatata RTA接口对接说明

## 概述

本项目已成功对接京东科技通用RTA接口-加密版本，实现了tatata媒体的RTA功能。

## 配置信息

- **媒体编码**: `maochengtatata`
- **加密密钥**: `DgubvyViFqY54OZs0i4NTg==`
- **签名密钥**: `581b8e22f09849c881bbe2797a3775de`
- **参竞策略ID**: `0341ceb6-90eb-460b-8cd2-6770b21c4481`
- **不参竞策略ID**: `3effdf9d-fdbf-30f9-f74b-275f03f61d13`

## 接口地址

- **预发环境**: `https://mk-pre.jr.jd.com/rta/genericaes/maochengtatata`
- **生产环境**: `https://mk.jr.jd.com/rta/genericaes/maochengtatata`

## 实现文件

### 核心类文件

1. **AES加密工具类**: `src/main/java/com/lwz/ads/util/AesUtils.java`
   - 提供AES加密和解密功能
   - 使用Base64编码的密钥

2. **签名工具类**: `src/main/java/com/lwz/ads/util/SignUtils.java`
   - 提供HmacSHA256签名功能
   - 支持参数排序和拼接

3. **请求Bean**: `src/main/java/com/lwz/ads/bean/rta/JDJREncryptedRtaReq.java`
   - 加密版本的RTA请求结构
   - 包含内部RequestData结构

4. **响应Bean**: `src/main/java/com/lwz/ads/bean/rta/JDJREncryptedRtaResp.java`
   - 加密版本的RTA响应结构
   - 包含参竞状态和结果信息

5. **处理器**: `src/main/java/com/lwz/ads/service/rta/ad/TatataAdHandler.java`
   - 继承AbsRtaAdHandler
   - 实现tatata RTA的完整处理逻辑

6. **枚举扩展**: `src/main/java/com/lwz/ads/constant/RtaAd.java`
   - 添加了`tatata`枚举值

### 测试文件

7. **单元测试**: `src/test/java/com/lwz/ads/test/TatataRtaUnitTest.java`
   - 包含6个测试方法，验证各个功能模块

## 接口流程

1. **构建requestData**
   - 设置设备ID类型和值（oaid_orgnl或imei）
   - 设置策略ID列表
   - 转换为JSON字符串

2. **生成签名**
   - 构建签名参数（requestId, mediaCode, timestamp, requestData）
   - 使用HmacSHA256算法生成签名

3. **加密requestData**
   - 使用AES算法加密requestData JSON字符串
   - 使用Base64编码

4. **发送请求**
   - 构建最终请求对象
   - 发送POST请求到RTA接口

5. **处理响应**
   - 解析响应JSON
   - 根据status字段判断是否参竞（1=参竞，0=不参竞）

## 测试结果

所有测试均已通过：

- ✅ AES加密解密测试
- ✅ 签名算法测试  
- ✅ 请求数据加密测试
- ✅ 完整请求构建测试
- ✅ TatataAdHandler测试
- ✅ 直接HTTP请求测试

## 使用方法

### 1. 运行测试

```bash
# 运行所有tatata RTA测试
mvn test -Dtest=TatataRtaUnitTest

# 运行单个测试
mvn test -Dtest=TatataRtaUnitTest#testAesEncryptDecrypt
```

### 2. 集成到系统

TatataAdHandler已经继承了AbsRtaAdHandler，会自动被Spring容器管理，无需额外配置即可使用。

### 3. 调用示例

```java
// 通过RTA服务调用
RtaRealReq rtaRealReq = new RtaRealReq();
rtaRealReq.setReqId("test-request-id");
rtaRealReq.setOaidMd5("test-oaid-md5");
rtaRealReq.setAdList(Arrays.asList(new RtaIdAd("strategy-id", RtaAd.tatata)));
rtaRealReq.setChannel(RtaChannel.xxx);

RtaSrcResult result = tatataAdHandler.requestRtaResult(rtaRealReq, restTemplate);
```

## 注意事项

1. **密钥安全**: 生产环境中应将加密密钥和签名密钥配置在安全的配置中心
2. **媒体编码**: 当前使用测试媒体编码，生产环境需要使用正式的媒体编码
3. **策略ID**: 参竞和不参竞的策略ID需要根据实际业务需求配置
4. **缓存策略**: 继承了父类的Redis缓存机制，缓存key前缀为"tatata:"

## 文档参考

实现基于 `src/test/resources/tatata/RTA.pdf` 中的京东科技通用RTA接口-加密版本文档。
