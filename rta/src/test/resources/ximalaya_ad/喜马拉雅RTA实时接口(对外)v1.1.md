# 喜马拉雅RTA实时接口(对外)v1.1
## 一、修订历史版本
| 版本 | 时间 | 修改 | 修订人 |
| --- | --- | --- | --- |
| 1.1 | 2025-08-13 | 新增 `user_weight_factor`、新增 `response_cache_time` | reedmi |
| 1.0 | 2025-07-11 | 初始版本 | Captain |

## 二、概述
此文档协助喜马广告客户，利用喜马侧自有数据以RTA实时接口的方式参与投放，文档中定义了接口和交互的标准规范。

本文档由喜马拉雅公司起草，最终解释权归喜马拉雅所有。

## 三、RTA核心配置
### （一）请求地址
生产环境：https://growth.ximalaya.com/growth-ad-feeds-rta-web/rta/std/{channel}

### （二）通信方式
- 通信协议：采用HTTP协议
- 请求方法：POST
- 序列化协议：protobuf3
- 额外支持：keep alive

### （三）HTTP请求头
`Content-Type:application/x-protobuf`

### （四）HTTP状态码
- 正常响应：返回状态码为HTTP 200 OK
- 异常响应：除200外的其他状态码均视为异常

### （五）异常处理
1. **异常定义**
    - HTTP状态码不等于200；
    - 数据格式错误，不能解析；
    - 必填字段缺失。
2. **异常处理规则**：出现异常时，喜马侧默认按“不投放”返回。

### （六）字段类型说明
- `required`：字段必填
- `optional`：字段选填

## 四、广告请求（Req对象）
### （一）Req对象详细字段及含义
| 字段名 | 是否必须 | 数据类型 | 描述 |
| --- | --- | --- | --- |
| id | required | string | 每次请求的唯一标识 |
| request_time | required | long | 请求时间（单位：ms），需在当前系统时间5分钟内 |
| rta_ids | required | []string | 本次请求对应的rta_id列表 |
| os_type | required | OsType Enum | 操作系统类型枚举值：<br>- UNKNOWN = 0（未知类型）<br>- ANDROID = 1（安卓）<br>- IOS = 2（苹果） |
| imei_md5 | optional | string | 安卓设备号的md5（imei）；安卓设备需满足`imei_md5`、`imei`、`oaid_md5`、`oaid`中至少一个不为空 |
| imei | optional | string | 安卓设备号的原值（imei） |
| oaid_md5 | optional | string | 安卓设备号的md5（oaid） |
| oaid | optional | string | 安卓设备号的原值（oaid） |
| idfa_md5 | optional | string | IOS设备号的md5（idfa）；IOS设备需满足`idfa_md5`、`idfa`中至少一个不为空 |
| idfa | optional | string | IOS设备号的原值（idfa） |
| current_caid | optional | string | 当前版本中广协的caid |
| last_caid | optional | string | 上一版本中广协的caid |
| custom_info | optional | string | 客户自定义信息，使用前需与喜马侧线下约定 |
| brand | optional | string | 手机厂商名 |
| sign | required | string | 签名，计算规则为`md5(id+requestTime+channel+secretKey)`；其中渠道名称（channel）和secretKey需与喜马侧线下约定 |
| channel | required | string | 请求渠道名称，由喜马分配 |

### （二）请求示例（protobuf3转Json格式）
#### 安卓广告请求示例
```json
{
  "id": "25cdb7aaf0515a",
  "request_time": 1706085273540,
  "channel": "toutiao",
  "os_type": 1,
  "oaid": "9de168ae59a48d1e",
  "sign": "e9111764aa1dac92567b7b20bffc0814"
}
```
> 注：此处测试用secretKey为“123456”

## 五、请求返回（Resp对象）
### （一）Resp对象详细字段及含义
| 字段名 | 是否必须 | 数据类型 | 描述 |
| --- | --- | --- | --- |
| id | required | string | 需与Req中定义的id一致 |
| result_type | required | ResultType Enum | 结果类型枚举值：<br>- ALL = 0（全部都投）<br>- NONE = 1（全部不投）<br>- PART = 2（只投指定部分） |
| result | optional | RtaResult Object array | 非必填，仅当`result_type=PART`（只投指定部分）时需填写，用于指定要投放的广告组，可多选 |
| quality_score | optional | double | 非必填，用户质量分，默认值为0 |
| code | required | int | 响应码，默认0（正常），其他值表示异常 |
| message | optional | string | 非必填，默认为空，异常时需填写异常信息 |
| response_cache_time | optional | int | 非必填，对本次响应的缓存时间，单位：秒 |

### （二）RtaResult对象（嵌套于Resp对象）
| 字段名 | 是否必须 | 数据类型 | 描述 |
| --- | --- | --- | --- |
| rta_id | optional | string | 需要投放的rtaId |
| quality_score | optional | Double | 非必填，质量分，默认值为0；现为邀请制功能，如有需求请联系客户运营 |
| user_weight_factor | optional | Double | 非必填，用户加权系数，最终出价=出价基础×该系数 |

### （三）返回示例（protobuf3转Json格式）
#### 1. 只投rtaId为20132，且质量分为1.2
```json
{
  "id": "25cdb7aaf0515a",
  "result_type": 2,
  "result": [
    {
      "rta_id": "20132",
      "quality_score": 1.2
    }
  ],
  "code": 0
}
```

#### 2. 只投rtaId为20132
```json
{
  "id": "25cdb7aaf0515a",
  "code": 0,
  "result_type": 2,
  "result": [
    {
      "rta_id": "20132"
    }
  ]
}
```

#### 3. 全部投放
```json
{
  "id": "4a0289d68a36d5",
  "code": 0,
  "result_type": 0
}
```

#### 4. 全部不投放
```json
{
  "id": "178edca1f9f2b",
  "code": 0,
  "result_type": 1
}
```

## 六、最新proto内容
```protobuf
syntax = "proto3";
option java_outer_classname = "XiMaRtaApi";

// 操作系统类型枚举
enum OsType {
  UNKNOWN_OS = 0; // 未知类型
  ANDROID = 1;    // Android
  IOS = 2;        // iOS
}

// 请求对象
message Req {
  string id = 1;                  // 请求唯一id
  int64 request_time = 2;         // 请求时间（ms）
  repeated string rta_ids = 3;    // rtaId列表
  OsType os_type = 4;             // 系统类型
  string imei_md5 = 5;            // 设备imei md5
  string imei = 6;                // 设备imei原值
  string oaid_md5 = 7;            // 设备oaid md5
  string oaid = 8;                // 设备oaid原值
  string idfa_md5 = 9;            // 设备idfa md5
  string idfa = 10;               // 设备idfa原值
  string current_caid = 11;       // 当前版本caid
  string last_caid = 12;          // 上一版本caid
  string custom_info = 13;        // 客户自定义信息（需线下约定）
  string brand = 14;              // 手机品牌
  string channel = 15;            // 渠道名称（喜马分配）
  string sign = 16;               // 签名（md5(id+request_time+channel+secretKey)）
}

// 投放结果对象（嵌套于Resp）
message RtaResult {
  string rta_id = 1;              // 需投放的rtaId
  double quality_score = 2;       // 质量分（默认0，邀请制功能）
  double user_weight_factor = 3;  // 用户加权系数（最终出价=基础出价×该系数）
}

// 响应对象
message Resp {
  // 结果类型枚举
  enum ResultType {
    ALL = 0;   // 全部都投
    NONE = 1;  // 全部不投
    PART = 2;  // 只投一部分
  }

  string id = 1;                          // 请求唯一id（与Req的id一致）
  int32 code = 2;                         // 响应码（0=正常，其他=异常）
  string message = 3;                     // 响应信息（code=0时为空）
  ResultType result_type = 4;             // 结果类型（PART时需填result）
  repeated RtaResult result = 5;          // 投放结果列表（PART类型必填）
  double quality_score = 6;               // 质量分（result_type=ALL时生效，默认0）
  uint32 response_cache_time = 7;         // 响应缓存时间（单位：秒）
}
```