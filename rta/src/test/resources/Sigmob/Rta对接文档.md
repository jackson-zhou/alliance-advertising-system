原文地址:https://o6n300x24z.feishu.cn/docx/Zk1EdD7WaoVd6CxCcllc8UHjnpe

Sigmob RTA 对接文档

# 文档版本

<table><tbody><tr><td colspan="1" rowspan="1">版本</td><td colspan="1" rowspan="1">发布时间</td><td colspan="1" rowspan="1">更新内容</td><td colspan="1" rowspan="1">发布者</td></tr><tr><td colspan="1" rowspan="1">1.0</td><td colspan="1" rowspan="1">2023.08.12</td><td colspan="1" rowspan="1">创建文档</td><td colspan="1" rowspan="1">严孝元</td></tr><tr><td colspan="1" rowspan="1">1.1</td><td colspan="1" rowspan="1">2023.11.14</td><td colspan="1" rowspan="1">支持caid上报</td><td colspan="1" rowspan="1">严孝元</td></tr></tbody></table>

# 接口内容

#### **Request**

URL: **由广告主提供**

Content-Type: application/x-protobuf;charset=UTF-8

Method: GET

Parameters:

td {white-space:nowrap;border:0.5pt solid #dee0e3;font-size:10pt;font-style:normal;font-weight:normal;vertical-align:middle;word-break:normal;word-wrap:normal;}

<table><tbody><tr><td><code>请求链接参数</code></td><td><code>参数类型</code></td><td><code>必传</code></td><td><code>说明</code></td><td><code>示例</code></td></tr><tr><td><code>idfa</code></td><td><code>string</code></td><td rowspan="5"><code>必填一项</code></td><td><code>iOS的原文IDFA，明文</code></td><td><code>idfa=FF6FD667-5E9C-4528-9C23- 7B76A497E0D5</code></td></tr><tr><td><code>imei_md5</code></td><td><code>string</code></td><td><code>Android的IMEI原文MD5值</code></td><td><code>imei_md5=25c862e35d1a4d97e582a63dd64cd929</code></td></tr><tr><td><code>oaid</code></td><td><code>string</code></td><td><code>Android的原文OAID明文</code></td><td><code>oaid=FF6FD667-5E9C-4528-9C23- 7B76A497E0D5</code></td></tr><tr><td><code>oaid_md5</code></td><td><code>string</code></td><td><code>Android的OAID原文MD5值</code></td><td><code>oaid_md5=25c862e35d1a4d97e582a63dd64cd929</code></td></tr><tr><td><code>caid</code></td><td><code>string</code></td><td><code>caid原文URLencode</code></td><td><code>caid=%5B%7B%22id%22%3A%22be59b17f2ec600b6928cb58da33cdd6d%22%2C%22version%22%3A%2220220111%22%7D%2C%7B%22id%22%3A%22645b4863746fd0437b1015b47fc86e60%22%2C%22version%22%3A%2220230330%22%7D%5D</code></td></tr><tr><td><code>自定义参数</code></td><td><code>string</code></td><td><code>可选</code></td><td><code>广告主自定义参数，会添加到QueryString上</code></td><td><code>aaa=bbb；</code><br><code>自定义传参部分，会对value做encode后传递</code></td></tr></tbody></table>

参数示例（模版）:

https://xxx.com?idfa={idfa}

https://xxx.com?imei_md5={imeimd5}

https://xxx.com?oaid={oaid}

https://xxx.com?oaid_md5={oaidmd5}&aaa=bbb

https://xxx.com?caid={caid}

#### **Response**

返回报文使用Protocol Buffers 3.0协议，协议如下：

syntax = "proto3";

message SigmobRtaResponse { bool matched = 1; // true：匹配，false：不匹配

repeated string labels = 2; // 标签列表 }

labels 业务含义

广告主侧可能有多种人群标识，针对每种人群标识，对应的定向、出价可能不同，有助于 精细化运营

# 配置流程

1.确定需要自定义传参，并提前提供 参数的key和 value；

  如果需要用到自定义参数，请明确参数名称和value，方便我方配置

2.确定是否有标签定义，如果有，需要在投放前，提供label标识及业务含义说明；如：

  标签：dau

  业务含义：首次拉活

3.提供接口请求地址；

4.我方运营在上线前，会做线上验证，需要广告主支持对 特定设备号做加白响应