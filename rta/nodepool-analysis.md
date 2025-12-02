# TKE节点池配置分析报告

## 📊 当前状态

### 节点池分布
- **np-jb26eosf** (主要节点池): 10个节点
- **np-n1776pzv** (备用节点池): 1个节点  
- **cls-rvm47s8v**: ❌ 不存在

### Pod分布情况
当前运行中的Pod主要分布在 np-jb26eosf 节点池（14个Pod），少量在 np-n1776pzv（1个Pod）。

---

## ✅ 已完成的配置

我已经为 Deployment 添加了节点亲和性配置，实现了优先调度策略：

```yaml
affinity:
  nodeAffinity:
    preferredDuringSchedulingIgnoredDuringExecution:
    - preference:
        matchExpressions:
        - key: tke.cloud.tencent.com/nodepool-id
          operator: In
          values:
          - np-jb26eosf
      weight: 100  # 优先使用
    - preference:
        matchExpressions:
        - key: tke.cloud.tencent.com/nodepool-id
          operator: In
          values:
          - np-n1776pzv
      weight: 50   # 备用节点池
```

**配置说明：**
1. ✅ 优先使用 `np-jb26eosf` 节点池（权重100）
2. ✅ 当 `np-jb26eosf` 资源不足时，会尝试调度到 `np-n1776pzv` 节点池（权重50）
3. ✅ 如果 `np-jb26eosf` 容量足够，Kubernetes调度器会优先将Pod调度到该节点池

---

## ⚠️ 注意事项

### 关于 cls-rvm47s8v 节点池
- 该节点池在当前集群中不存在
- 如果确实需要使用该节点池，需要在TKE控制台创建

### 关于将 np-n1776pzv 节点数改为0
如果要让 `np-n1776pzv` 的机器改为0台，需要在**TKE控制台**进行操作：

1. **调整节点池节点数**：
   - 登录 TKE 控制台
   - 找到 `np-n1776pzv` 节点池
   - 将节点数量调整为0

2. **或者删除该节点池**（如果不再需要）

---

## 🔧 当前资源使用情况

查看节点资源使用：
```bash
kubectl top nodes
```

查看Pod分布：
```bash
kubectl get pods -n default -l app=ads-rta -o wide
```

---

## 📝 配置效果

配置生效后，新的Pod会：
1. **优先尝试**调度到 `np-jb26eosf` 节点池
2. 如果该节点池资源不足，才会尝试调度到 `np-n1776pzv` 节点池
3. 原有Pod会保持不变，直到滚动更新

---

## 🎯 建议

1. 如果需要使用 `cls-rvm47s8v` 节点池，请先在TKE控制台创建
2. 当前配置已经实现了优先使用主要节点池的策略
3. 可以通过调整Replicas数量来控制需要多少台机器
4. 定期监控节点资源使用情况，避免资源不足

---

生成时间: $(date '+%Y-%m-%d %H:%M:%S')

