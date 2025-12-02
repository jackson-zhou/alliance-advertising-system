**[https://ad.bilibili.com/effect-ads/#/school/api-doc?articleId=595]()**

**RTA技术对接文档**

更新于2025-05-26

## 一、修订历史

| 修订人 | 修订日期 | 修订描述                                    |
| ------ | -------- | ------------------------------------------- |
| 咸菜   | 20230714 | 细化返回字段说明等并更新ocpx值说明          |
| 空痕   | 20230906 | 补充自定义附加信息字段rta_request_extra说明 |
| 茄茄   | 20231117 | 下发请求字段中设备信息新增支持osv和model    |
| 紫辣祈 | 20240410 | 新增账户层级客户自定义标签                  |
| 紫辣祈 | 20240530 | 新增宏参数格式                              |
| 紫辣祈 | 20240628 | 新增回传示例                                |
| 紫辣祈 | 20240723 | 新增出价模块的取值说明                      |
| Ver斯  | 20240826 | 更新ocpx值说明                              |

## 二、技术对接

### 1、协议简述

广告主有投放RTA广告的业务，需严格按照协议内容进行系统对接

#### 1.1 通信协议

支持https加密协议，post方式请求，传输协议为protobuf3
https header 默认使用" Content-Type":“x-protobuf”

#### 1.2 性能要求

响应时间99线（99%的请求都能被响应），60ms（网络延时+广告主处理请求时间）

#### 1.3 服务器部署区域

上海机房，广告主可根据服务器区域预估网络延时（请求方发出请求到接收方收到请求的时间+接收方回复请求到请求方收到回复的时间），一般可认为距离越近，延时越小

### 2、服务数据交互

#### 2.1 协议定义

```protobuf
syntax = "proto3";
option java_package = "com.bilibili.rta.proto";

message Request {
  // 此请求的唯一id
  string request_id = 1;

  // 请求账户id
  repeated int64 account_ids = 2;

  // 设备信息
  Device device = 3;

  // 账号信息
  repeated AccountInfo account_infos = 4;
}

message Device {
  //设备类型
  OsType os_type = 1;

  // IOS6.0及以上的 idfaMd5 值号
  string idfa_md5 = 2;

  // 安卓设备的imei号的md5值, 
  string imei_md5 = 3;

  // oaid Md5 值
  string oaid_md5 = 4;

  //系统冷启时间（客户端上报）
  string boot_time = 5;
  
  //系统最近更新时间（客户端上报）
  string update_time = 6;
  
  // 设备终端ip
  string ip = 7;

  string caid = 8;

  string ua = 9;
  
  //系统初始化时间（客户端上报）
  string initial_time = 10;
  
  //操作系统版本号
  string osv = 11;
  
  //设备型号
  string model = 12;
}

message AccountInfo {
  // 账号ID
  uint64 account_id = 1;
  
  // 实验ID，0为默认无效值
  uint32 exp_id = 2;
}

//设备类型
enum OsType {
  //非安卓苹果系统
  UNKNOWN = 0;

  //安卓系统
  ANDROID = 1;

  //苹果系统
  IOS = 2;
}

//返回
message Response {
  //对应Request中的request_id
  string request_id = 1;

  //全部参与竞价，全部不参与竞价，部分不参与竞价
  StatusCode status_code = 2;

  //如果是部分参竞，需要填写不参竞的账号对象以json示例如：[{"accound_id":1},{"accound_id":2}] 代表，1,2两个账号不参竞
  repeated UserInfo user_infos = 3;

  //对参竞账号补充信息，如给出价信息和sku商品信息等，含义为在参竞的基础上以某个价格或者其他细粒度的维度参竞
  repeated UserInfo bid_user_info = 4;
  
  //B站会首先做URLEncoding替换监测链接中的`__RTA_REQUEST_EXTRA__` 宏参数 URLEncoding 参考https://datatracker.ietf.org/doc/html/rfc3986#section-2.3
  string rta_request_extra = 6;
}

message ExtraData{
  string key = 1;
  string value = 2;
}

//竞价状态
enum StatusCode {
  //全部参与竞价
  ALL_YES = 0;

  //全部不参与竞价
  ALL_NO = 1;

  //部分参与竞价
  NOT_ALL = 2;
}

//有限制参竞的账户信息，后面扩展可返回有限参竞的账号信息
message UserInfo {
  // 账号id
  int64 account_id = 1;

  // cpc竞价系数，如：[{"account_id":1," "rta_bid_ratio":2}] 表示在账号1下的广告参竞时，以投放端(cpc出价*2)元要这个流量 
  double rta_bid_ratio = 2;

  // cpc出价，单位为分，如：[{"account_id":1,"adv_price":300}] 表示在账号1下的广告参竞时，以3元cpc出价要这个流量
  double adv_price = 3;
  
  //dpa商品id列表
  repeated string sku_id_list = 4;

  // ocpx优化数组
  repeated OcpxInfo ocpx_infos = 5;

  // 客户自定义账号标签
  int64 rta_user_tag = 6;
}

message OcpxInfo {
  // ocpx优化目标
  int32 ocpx_type = 1;

  // cpa出价，单位为分
  double cpa_price = 2;

  //cpa出价系数，范围0.5~2
  double cpa_ratio = 3;
}
```

#### 2.2 请求字段说明

##### Request 字段说明

| 字段名称      | 是否必须 | 类型                                                                                                                  | 参数说明               |
| ------------- | -------- | --------------------------------------------------------------------------------------------------------------------- | ---------------------- |
| request_id    | 是       | string                                                                                                                | 请求唯一标识           |
| account_ids   | 是       | array `<int64>`                                                                                                     | 请求账户id             |
| device        | 是       | object ([Device](https://ad.bilibili.com/effect-ads/#device-%E5%AD%97%E6%AE%B5%E8%AF%B4%E6%98%8E))                       | 本次请求的用户设备信息 |
| account_infos | 是       | array `<object>` ([AccountInfo](https://ad.bilibili.com/effect-ads/#accountinfo-%E5%AD%97%E6%AE%B5%E8%AF%B4%E6%98%8E)) | 媒体侧账号信息         |

##### Device 字段说明

| 字段名称     | 是否必须 | 类型   | 参数说明                                                                                                                                                   |
| ------------ | -------- | ------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------- |
| os_type      | 是       | enum   | 设备类型 UNKNOWN,ANDROID,IOS                                                                                                                               |
| imei_md5     | 是       | string | imei Md5值，lower_case(md5({imei}))                                                                                                                        |
| oaid_md5     | 是       | string | oaid Md5值，lower_case(md5({oaid}))                                                                                                                        |
| idfa_md5     | 是       | string | idfa Md5值，lower_case(md5({idfa}))                                                                                                                        |
| ip           | 否       | string | 设备ip（默认不传，需要通过法务合规审批，如需要请联系媒体侧运营人员）                                                                                       |
| caid         | 否       | string | 设备caid，仅ios有，格式为：[版本1]*[签名1]%2C[版本2]* [签名2]，如：20220111_18756f49e1ba3c95c5405e503930f8c2%2C20230330_76e441ca5378e3b4b0a7a8363cc712e3 |
| ua           | 否       | string | 设备UA标识（默认不传，需要通过法务合规审批，如需要请联系媒体侧运营人员）                                                                                   |
| boot_time    | 否       | string | 系统冷启时间，仅IOS，取不到传空字符串（默认不传，需要通过法务合规审批，如需要请联系媒体侧运营人员）                                                        |
| update_time  | 否       | string | 系统最近更新时间，仅IOS，取不到传空字符串（默认不传，需要通过法务合规审批，如需要请联系媒体侧运营人员）                                                    |
| initial_time | 否       | string | 系统初始化时间，仅IOS取不到传空字符串（默认不传，需要通过法务合规审批，如需要请联系媒体侧运营人员）                                                        |
| osv          | 否       | string | 操作系统版本号，例如8.1.0（默认不传，需要通过法务合规审批，如需要请联系媒体侧运营人员）                                                                    |
| model        | 否       | string | 设备型号，例如iphone13（默认不传，需要通过法务合规审批，如需要请联系媒体侧运营人员）                                                                       |

##### AccountInfo 字段说明

| 字段名称   | 是否必须 | 类型   | 参数说明        |
| ---------- | -------- | ------ | --------------- |
| account_id | 是       | uint64 | B站广告主账号ID |
| exp_id     | 是       | uint32 | 实验分桶id      |

#### 2.3 返回字段说明

##### Response 字段说明

| 字段名称          | 是否必须 | 类型                                                                                                            | 参数说明                                                                                                                                           |
| ----------------- | -------- | --------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------- |
| request_id        | 是       | string                                                                                                          | 返回id与请求id对应                                                                                                                                 |
| status_code       | 是       | enum                                                                                                            | 状态码，ALL_YES（参竞）,ALL_NO（不参竞）,NOT_ALL（部分参竞）                                                                                       |
| user_infos        | 否       | array `<object>` ([UserInfo](https://ad.bilibili.com/effect-ads/#userinfo-%E5%AD%97%E6%AE%B5%E8%AF%B4%E6%98%8E)) | 部分参竞时必填此字段，含义为不参竞的账号信息，为空认为全部参竞。示例：[{“accound_id”:1},{“accound_id”:2}] 代表，1,2两个账号不参竞              |
| bid_user_info     | 否       | array `<object>` ([UserInfo](https://ad.bilibili.com/effect-ads/#userinfo-%E5%AD%97%E6%AE%B5%E8%AF%B4%E6%98%8E)) | 参竞详情信息，对参竞账号进行更细粒度的限制 [{“account_id”:1,“rta_bid_ratio”:2}] 表示账号1下的广告参竞时，以投放端cpc出价*2要这个流量           |
| rta_request_extra | 否       | string                                                                                                          | B站会首先做URLEncoding替换监测链接中的 `__RTA_REQUEST_EXTRA__` 宏参数 URLEncoding 参考 https://datatracker.ietf.org/doc/html/rfc3986#section-2.3 |

##### UserInfo 字段说明

| 字段名称      | 是否必须 | 类型                                                                                                            | 参数说明                                                                                                                                                                                     |
| ------------- | -------- | --------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| account_id    | 是       | int64                                                                                                           | B站广告主账号ID                                                                                                                                                                              |
| rta_bid_ratio | 否       | double                                                                                                          | CPC出价系数，仅对CPC出价单元生效，OCPX出价方式不生效，不支持商品维度出价，与adv_price互斥，范围 [1.0~10.0] 支持3位小数，可以回复0                                                            |
| adv_price     | 否       | double                                                                                                          | CPC出价，单位分，仅对CPC出价单元生效，OCPX出价不生效，不支持商品维度出价， 支持3位小数；最小值0，低于投放端底价则按底价参竞                                                                  |
| sku_id_list   | 否       | array `<string>`                                                                                              | 参竞商品id列表，支持不同账号挑选不同参竞商品，示例：{“account_id”:1,“sku_id_list”:[“a”,“b”],“account_id”:2,“sku_id_list”:[“b”,“c”]} 表示账号1商品a和b参竞，账号2商品b和c参竞 |
| ocpx_infos    | 否       | array `<object>` ([OcpxInfo](https://ad.bilibili.com/effect-ads/#ocpxinfo-%E5%AD%97%E6%AE%B5%E8%AF%B4%E6%98%8E)) | OCPX 目标以及出价，不支持商品维度出价                                                                                                                                                        |
| rta_user_tag  | 否       | int64                                                                                                           | 客户自定义账号标签                                                                                                                                                                           |

##### OcpxInfo 字段说明

| 字段名称  | 是否必须 | 类型   | 参数说明                                                                                                                                                                                                                          |
| --------- | -------- | ------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| ocpx_type | 是       | int32  | OCPX类型参考"4. ocpx值说明"，每次返回OCPX类型和投放端选择的转化类型一致时才能成功用RTA出价，否则用投放端出价。如：某账号同时投放目标A和目标B，本次仅返回目标A出价a，则该账号下A目标广告用a出价参竞，B目标广告用投放端设置出价参竞 |
| cpa_price | 否       | double | CPA出价，单位分， 支持3位小数 可以回复0，0代表使用投放端出价                                                                                                                                                                      |
| cpa_ratio | 否       | double | CPA出价系数，范围 [0.5~2] 与cpa_price互斥                                                                                                                                                                                         |

### 3、远程服务规范

#### 3.1 注册账户

在哔哩哔哩注册账户，该账户指定用于投放RTA物料

#### 3.2 响应规范

所有第三方服务超时上限60ms，视为接受本次投放

### 4、ocpx值说明

| OCPX 类型                    | 枚举值 | 说明                |
| ---------------------------- | ------ | ------------------- |
| APP_DOWNLOAD                 | 1      | 安卓下载            |
| APP_ACTIVE                   | 2      | 应用激活            |
| GAME_SUBSCRIBE_API           | 3      | 游戏预约            |
| FORM_SUBMIT                  | 4      | 表单提交            |
| ORDER_PLACE                  | 5      | 订单提交            |
| APP_INSTALL                  | 6      | 安卓安装            |
| USER_REGISTER                | 7      | 用户注册            |
| VIDEO_PLAY                   | 9      | 稿件播放            |
| USER_FOLLOW                  | 10     | 用户关注            |
| USER_COST                    | 11     | 应用内付费(首次)    |
| GAME_ACTIVE_API              | 12     | 安卓游戏激活        |
| CLUE_VALID                   | 13     | 有效线索            |
| LP_CALLUP                    | 14     | 落地页店铺调起      |
| RETENTION                    | 16     | 次日留存            |
| APP_CALLUP                   | 17     | 应用内访问          |
| FORM_USER_COST               | 18     | 表单付费            |
| LP_CALLUP_SUCC               | 19     | 应用唤起            |
| LP_CALLUP_SUCC_STAY          | 20     | 店铺停留            |
| ENTERPRISE_ACCOUNT_SUBSCRIBE | 21     | 账号关注（企业号）  |
| ACCOUNT_SUBSCRIBE            | 22     | 账号关注（普通号）  |
| FISRT_ORDER_PLACE            | 24     | 首次购买            |
| DYNAMIC_DETAIL_BROWSE        | 25     | 图文/动态详情页浏览 |
| ACTIVITY_PAGE_PULL_UP        | 26     | 活动页浮层拉起      |
| FIRST_COMMENT_COPY           | 27     | 首条评论复制        |
| UNDER_BOX_LINK_CLICK         | 28     | 框下链接点击        |
| COMMENT_CLICK                | 30     | 评论链接点击        |
| SHOPPING_CART                | 31     | 小黄车点击          |
| PAID_IN_24H_ROI              | 32     | 24小时付费ROI       |
| PAID_IN_7D_COST              | 33     | 每次付费            |
| WX_COPY                      | 34     | 微信复制            |
| APPLY                        | 35     | 完件                |
| CREDIT                       | 36     | 授信                |
| WITHDRAW_DEPOSITS            | 37     | 放款                |
| ACTION_VALID                 | 38     | 关键行为            |
| VIDEO_LIKE                   | 39     | 稿件点赞            |
| CLICK                        | 41     | 点击                |
| WX_ADD_FANS                  | 42     | 微信加粉            |
| LIVE_ENTRY                   | 43     | 直播间进人          |
| LIVE_RESERVE                 | 44     | 直播预约            |
| FIRST_DAY_ROI                | 46     | 首日付费ROI         |
| LIVE_CALLUP                  | 47     | 直播间商品点击      |
| LIVE_STAY                    | 48     | 直播间停留          |
| COMPONENT_CLICK              | 50     | 组件点击            |
| VIDEO_ENGAGEMENT             | 52     | 稿件互动            |
| MESSAGE_CHAT                 | 53     | 私信开口            |
| IN_APP_CHARGE_24H_ROI        | 54     | 24小时变现ROI       |
| PAID_IN_7D_ROI               | 56     | 7日付费ROI          |
| GAME_CHARGE_IN_24H_MIX       | 57     | 24小时混合变现ROI   |
| RETENTION_7D                 | 58     | 7日留存             |
| DAILY_RETENTION              | 59     | 每日留存            |
| USER_KEY_ACTIONS             | 60     | 客户自定义关键行为  |

### 5、宏参数

| 宏参数               | 释义               | 枚举值含义                                                                                                                                                                                                                                            |
| -------------------- | ------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `__RTAUSERTAG__`   | 客户自定义账号标签 | 客户自定义                                                                                                                                                                                                                                            |
| `__RTA_BID_MODE__` | 出价模式           | 1.取值为"0"代表"兜底"走客户平台设置出价；``2.取值为"1"代表"cpc出价"生效``3.取值为"2"代表"cpa出价"生效 ``4.取值为"4"代表"深层cpa出价"生效``5.取值为"9"代表"cpc出价系数"生效 ``6.取值为"10"代表"cpa出价系数"生效``7.取值为"12"代表"深层cpa出价系数"生效 |

### 6、附录

#### 6.1 部分账户参竞返回示例

```prolog
{
  "request_id": "123456789",
  "status_code": "NOT_ALL",
  "user_infos": [
    {
      "account_id": 2
    }
  ],
  "bid_user_info": [
    {
      "account_id": 1,
      "rta_bid_ratio": 2.0
    },
    {
      "account_id": 3,
      "adv_price": 120.0,
      "sku_id_list": ["d", "e"],
      "ocpx_infos": {
        "ocpx_type": 1,
        "cpa_price": 300.0
      },
      "rta_user_tag": 100
    }
  ],
  "rta_request_extra": "encoded_value_replaced_by_Bilibili"
}
```

#### 6.2 出价返回生效逻辑

##### RTA_CPC出价

| 项目         | 说明                                                                                           |
| ------------ | ---------------------------------------------------------------------------------------------- |
| 账号标签     | 576                                                                                            |
| 出价字段     | adv_price                                                                                      |
| 出价系数字段 | rta_bid_ratio                                                                                  |
| 取值规则     | adv_price优先级高于rta_bid_ratio，即出价字段不用可与出价系数同时使用，且出价优先级高于出价系数 |

##### RTA_CPA出价

| 项目         | 说明                                                                                            |
| ------------ | ----------------------------------------------------------------------------------------------- |
| 账号标签     | 575                                                                                             |
| 出价字段     | cpaPrice                                                                                        |
| 出价系数字段 | cpaPriceRatio                                                                                   |
| 取值规则     | cpaPrice 优先级高于 cpaPriceRatio，即出价字段不用可与出价系数同时使用，且出价优先级高于出价系数 |
