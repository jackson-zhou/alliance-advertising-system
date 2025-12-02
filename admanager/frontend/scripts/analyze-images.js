import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';
import sharp from 'sharp';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

// 目标目录
const targetDir = path.resolve(__dirname, '../../src/main/resources/static/app/images/captcha');
const devTargetDir = path.resolve(__dirname, '../public/images/captcha');

// 分析图片质量和复杂度
async function analyzeImage(imagePath) {
  try {
    const image = sharp(imagePath);
    const metadata = await image.metadata();
    const { data, info } = await image
      .raw()
      .toBuffer({ resolveWithObject: true });
    
    const width = info.width;
    const height = info.height;
    const channels = info.channels;
    const pixels = width * height;
    
    // 计算颜色方差（检测大片颜色相近的区域）
    const rValues = [];
    const gValues = [];
    const bValues = [];
    
    for (let i = 0; i < data.length; i += channels) {
      rValues.push(data[i]);
      gValues.push(data[i + 1]);
      bValues.push(data[i + 2]);
    }
    
    // 计算RGB的方差
    const rVariance = calculateVariance(rValues);
    const gVariance = calculateVariance(gValues);
    const bVariance = calculateVariance(bValues);
    const avgVariance = (rVariance + gVariance + bVariance) / 3;
    
    // 将图片转换为灰度图进行边缘检测
    const grayscale = await image
      .greyscale()
      .raw()
      .toBuffer();
    
    // 简单的边缘检测：计算相邻像素的差异
    let edgeScore = 0;
    const threshold = 30; // 边缘阈值
    
    for (let y = 1; y < height - 1; y++) {
      for (let x = 1; x < width - 1; x++) {
        const idx = y * width + x;
        const current = grayscale[idx];
        
        // Sobel算子简化版：检测水平和垂直边缘
        const right = grayscale[idx + 1];
        const bottom = grayscale[idx + width];
        
        const hDiff = Math.abs(current - right);
        const vDiff = Math.abs(current - bottom);
        
        if (hDiff > threshold || vDiff > threshold) {
          edgeScore++;
        }
      }
    }
    
    // 边缘密度（边缘像素占总像素的比例）
    const edgeDensity = edgeScore / ((width - 2) * (height - 2));
    
    // 计算局部颜色变化（检测大片单色区域）
    // 将图片分成网格，检查每个网格的颜色变化
    const gridSize = 10; // 10x10网格
    const gridWidth = Math.floor(width / gridSize);
    const gridHeight = Math.floor(height / gridSize);
    let uniformGrids = 0;
    
    for (let gy = 0; gy < gridHeight; gy++) {
      for (let gx = 0; gx < gridWidth; gx++) {
        const startX = gx * gridSize;
        const startY = gy * gridSize;
        const endX = Math.min(startX + gridSize, width);
        const endY = Math.min(startY + gridSize, height);
        
        const gridRValues = [];
        const gridGValues = [];
        const gridBValues = [];
        
        for (let y = startY; y < endY; y++) {
          for (let x = startX; x < endX; x++) {
            const idx = (y * width + x) * channels;
            gridRValues.push(data[idx]);
            gridGValues.push(data[idx + 1]);
            gridBValues.push(data[idx + 2]);
          }
        }
        
        const gridRVariance = calculateVariance(gridRValues);
        const gridGVariance = calculateVariance(gridGValues);
        const gridBVariance = calculateVariance(gridBValues);
        const gridAvgVariance = (gridRVariance + gridGVariance + gridBVariance) / 3;
        
        // 如果网格颜色方差很小，认为是单色区域
        if (gridAvgVariance < 200) {
          uniformGrids++;
        }
      }
    }
    
    const uniformRatio = uniformGrids / (gridWidth * gridHeight);
    
    return {
      colorVariance: avgVariance,
      edgeDensity: edgeDensity,
      uniformRatio: uniformRatio,
      score: avgVariance * 0.4 + edgeDensity * 1000 * 0.4 + (1 - uniformRatio) * 1000 * 0.2 // 综合评分
    };
  } catch (error) {
    console.error(`分析图片失败 ${imagePath}:`, error.message);
    return null;
  }
}

// 计算方差
function calculateVariance(values) {
  const mean = values.reduce((a, b) => a + b, 0) / values.length;
  const variance = values.reduce((sum, val) => sum + Math.pow(val - mean, 2), 0) / values.length;
  return variance;
}

// 分析所有图片并删除不合格的
async function analyzeAndFilterImages() {
  console.log('🔍 开始分析图片质量...\n');
  
  if (!fs.existsSync(targetDir)) {
    console.error('❌ 目标目录不存在:', targetDir);
    return;
  }
  
  const imageFiles = fs.readdirSync(targetDir)
    .filter(f => f.startsWith('captcha-') && f.endsWith('.jpg'))
    .sort();
  
  console.log(`📊 找到 ${imageFiles.length} 张图片，开始分析...\n`);
  
  const results = [];
  const toDelete = [];
  
  for (const file of imageFiles) {
    const imagePath = path.join(targetDir, file);
    const analysis = await analyzeImage(imagePath);
    
    if (!analysis) {
      toDelete.push(file);
      continue;
    }
    
    // 判断标准：
    // 1. 颜色方差过低（< 500）：大片颜色相近
    // 2. 边缘密度过低（< 0.1）：构图简单
    // 3. 单色区域比例过高（> 0.5）：大片单色区域
    const shouldDelete = 
      analysis.colorVariance < 500 ||
      analysis.edgeDensity < 0.1 ||
      analysis.uniformRatio > 0.5;
    
    results.push({
      file,
      ...analysis,
      shouldDelete
    });
    
    if (shouldDelete) {
      toDelete.push(file);
      console.log(`❌ ${file}: 颜色方差=${analysis.colorVariance.toFixed(0)}, 边缘密度=${analysis.edgeDensity.toFixed(3)}, 单色区域=${(analysis.uniformRatio * 100).toFixed(1)}%`);
    } else {
      console.log(`✅ ${file}: 颜色方差=${analysis.colorVariance.toFixed(0)}, 边缘密度=${analysis.edgeDensity.toFixed(3)}, 单色区域=${(analysis.uniformRatio * 100).toFixed(1)}%`);
    }
  }
  
  console.log(`\n📊 分析完成:`);
  console.log(`   总计: ${imageFiles.length} 张`);
  console.log(`   合格: ${imageFiles.length - toDelete.length} 张`);
  console.log(`   不合格: ${toDelete.length} 张`);
  
  if (toDelete.length > 0) {
    console.log(`\n🗑️  删除 ${toDelete.length} 张不合格图片...`);
    
    for (const file of toDelete) {
      try {
        // 删除生产目录
        const prodPath = path.join(targetDir, file);
        if (fs.existsSync(prodPath)) {
          fs.unlinkSync(prodPath);
        }
        
        // 删除开发目录
        const devPath = path.join(devTargetDir, file);
        if (fs.existsSync(devPath)) {
          fs.unlinkSync(devPath);
        }
        
        console.log(`   ✅ 已删除: ${file}`);
      } catch (error) {
        console.error(`   ❌ 删除失败: ${file}`, error.message);
      }
    }
    
    console.log(`\n✅ 删除完成，剩余 ${imageFiles.length - toDelete.length} 张图片`);
  }
  
  return imageFiles.length - toDelete.length;
}

// 执行分析
analyzeAndFilterImages().catch(console.error);

