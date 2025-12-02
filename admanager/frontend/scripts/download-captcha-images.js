import https from 'https';
import http from 'http';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

// Unsplash API配置
// 请访问 https://unsplash.com/developers 申请免费的API Key
// 将您的Access Key填写在下面的变量中
const UNSPLASH_ACCESS_KEY = process.env.UNSPLASH_ACCESS_KEY || 'nxF7sCqj6Lxl9Vw-c5RulPTLHTWyDsOqdv4_GwBGvX4'; // 从环境变量读取，或直接填写在这里

// 目标目录
const targetDir = path.resolve(__dirname, '../../src/main/resources/static/app/images/captcha');
const devTargetDir = path.resolve(__dirname, '../public/images/captcha');

// 确保目录存在
if (!fs.existsSync(targetDir)) {
  fs.mkdirSync(targetDir, { recursive: true });
}
if (!fs.existsSync(devTargetDir)) {
  fs.mkdirSync(devTargetDir, { recursive: true });
}

// 下载图片的函数（支持重定向，包括相对路径）
function downloadImage(url, filename) {
  return new Promise((resolve, reject) => {
    const protocol = url.startsWith('https') ? https : http;
    
    const followRedirect = (redirectUrl, baseUrl) => {
      // 处理相对路径的重定向
      let fullUrl = redirectUrl;
      if (redirectUrl.startsWith('/')) {
        // 相对路径，需要拼接域名
        try {
          const urlObj = new URL(baseUrl);
          fullUrl = `${urlObj.protocol}//${urlObj.host}${redirectUrl}`;
        } catch (e) {
          reject(new Error(`Invalid redirect URL: ${redirectUrl}`));
          return;
        }
      } else if (!redirectUrl.startsWith('http')) {
        // 相对路径，需要拼接基础路径
        try {
          const urlObj = new URL(baseUrl);
          const basePath = urlObj.pathname.substring(0, urlObj.pathname.lastIndexOf('/'));
          fullUrl = `${urlObj.protocol}//${urlObj.host}${basePath}/${redirectUrl}`;
        } catch (e) {
          reject(new Error(`Invalid redirect URL: ${redirectUrl}`));
          return;
        }
      }
      
      const redirectProtocol = fullUrl.startsWith('https') ? https : http;
      redirectProtocol.get(fullUrl, (response) => {
        if (response.statusCode >= 300 && response.statusCode < 400 && response.headers.location) {
          // 继续跟随重定向
          followRedirect(response.headers.location, fullUrl);
          return;
        }
        
        if (response.statusCode !== 200) {
          reject(new Error(`Failed to download: ${response.statusCode}`));
          return;
        }
        
        const filePath = path.join(targetDir, filename);
        const fileStream = fs.createWriteStream(filePath);
        
        response.pipe(fileStream);
        
        fileStream.on('finish', () => {
          fileStream.close();
          // 同时复制到开发环境的 public 目录
          if (fs.existsSync(devTargetDir)) {
            const devFilePath = path.join(devTargetDir, filename);
            fs.copyFileSync(filePath, devFilePath);
          }
          console.log(`✅ Downloaded: ${filename}`);
          resolve(filePath);
        });
        
        fileStream.on('error', (err) => {
          fs.unlink(filePath, () => {});
          reject(err);
        });
      }).on('error', reject);
    };
    
    protocol.get(url, (response) => {
      if (response.statusCode >= 300 && response.statusCode < 400 && response.headers.location) {
        // 处理重定向
        followRedirect(response.headers.location, url);
        return;
      }
      
      if (response.statusCode !== 200) {
        reject(new Error(`Failed to download: ${response.statusCode}`));
        return;
      }
      
      const filePath = path.join(targetDir, filename);
      const fileStream = fs.createWriteStream(filePath);
      
      response.pipe(fileStream);
      
      fileStream.on('finish', () => {
        fileStream.close();
        // 同时复制到开发环境的 public 目录
        if (fs.existsSync(devTargetDir)) {
          const devFilePath = path.join(devTargetDir, filename);
          fs.copyFileSync(filePath, devFilePath);
        }
        console.log(`✅ Downloaded: ${filename}`);
        resolve(filePath);
      });
      
      fileStream.on('error', (err) => {
        fs.unlink(filePath, () => {});
        reject(err);
      });
    }).on('error', reject);
  });
}

// 使用Unsplash API下载科技主题图片
async function downloadImageFromUnsplash(keyword, filename) {
  return new Promise((resolve, reject) => {
    if (!UNSPLASH_ACCESS_KEY) {
      reject(new Error('Unsplash API Key未配置'));
      return;
    }
    
    // 使用regular尺寸（1080px），然后裁剪到300x150，确保图片细节丰富
    // orientation=landscape 确保横向图片，适合验证码
    const url = `https://api.unsplash.com/photos/random?query=${encodeURIComponent(keyword)}&orientation=landscape&w=300&h=150&client_id=${UNSPLASH_ACCESS_KEY}`;
    
    https.get(url, (response) => {
      let data = '';
      
      response.on('data', (chunk) => {
        data += chunk;
      });
      
      response.on('end', () => {
        if (response.statusCode !== 200) {
          reject(new Error(`Unsplash API错误: ${response.statusCode}`));
          return;
        }
        
        try {
          const jsonData = JSON.parse(data);
          const imageUrl = jsonData.urls?.regular || jsonData.urls?.small;
          
          if (!imageUrl) {
            reject(new Error('无法获取图片URL'));
            return;
          }
          
          // 下载实际图片
          downloadImage(imageUrl, filename)
            .then(resolve)
            .catch(reject);
        } catch (error) {
          reject(new Error(`解析Unsplash响应失败: ${error.message}`));
        }
      });
    }).on('error', reject);
  });
}

// 下载科技感、未来感图片
// 使用多个图片源以确保多样性，并选择科技主题的图片
async function downloadImages(targetCount = 100, clearExisting = false) {
  console.log(`📥 开始下载科技感验证码图片...`);
  console.log(`📁 目标目录: ${targetDir}`);
  
  // 检查现有图片
  let existingFiles = [];
  if (fs.existsSync(targetDir)) {
    existingFiles = fs.readdirSync(targetDir).filter(f => f.startsWith('captcha-') && f.endsWith('.jpg')).sort();
  }
  
  console.log(`📊 现有图片: ${existingFiles.length} 张`);
  
  // 如果需要清空或找到缺失的图片
  if (clearExisting) {
    console.log('🗑️  清空现有图片...');
    
    // 清空生产目录
    existingFiles.forEach(file => {
      try {
        fs.unlinkSync(path.join(targetDir, file));
      } catch (err) {
        console.error(`   删除失败: ${file}`, err.message);
      }
    });
    
    // 清空开发目录
    if (fs.existsSync(devTargetDir)) {
      const devExistingFiles = fs.readdirSync(devTargetDir).filter(f => f.startsWith('captcha-') && f.endsWith('.jpg'));
      devExistingFiles.forEach(file => {
        try {
          fs.unlinkSync(path.join(devTargetDir, file));
        } catch (err) {
          console.error(`   删除失败: ${file}`, err.message);
        }
      });
    }
    
    console.log('✅ 图片清空完成\n');
    existingFiles = [];
  }
  
  // 找出缺失的图片编号
  const existingIndices = existingFiles.map(f => {
    const match = f.match(/captcha-(\d+)\.jpg/);
    return match ? parseInt(match[1]) : 0;
  }).filter(n => n > 0);
  
  const allIndices = Array.from({ length: targetCount }, (_, i) => i + 1);
  const missingIndices = allIndices.filter(idx => !existingIndices.includes(idx));
  
  console.log(`📊 需要下载: ${missingIndices.length} 张图片\n`);
  
  if (missingIndices.length === 0) {
    console.log('✅ 所有图片已存在，无需下载');
    return;
  }
  
  const images = [];
  
  // 科技感、未来感图片关键词
  // 选择细节丰富、变化大的关键词，避免空白区域
  const techKeywords = [
    // 电路和电子相关（细节丰富）
    'circuit board', 'electronic circuit', 'pcb design', 'microchip', 'integrated circuit',
    'digital circuit', 'computer chip', 'semiconductor', 'electronics components',
    // 科技和未来感（纹理丰富）
    'cyberpunk city', 'futuristic city', 'neon lights', 'holographic display', 'digital art',
    'neural network', 'ai visualization', 'data visualization', 'quantum computing',
    // 太空和科幻（细节多）
    'galaxy', 'nebula', 'space station', 'sci-fi technology', 'astronaut technology',
    'space exploration', 'cosmic', 'starry sky', 'universe',
    // 代码和网络（图案丰富）
    'code', 'programming', 'binary code', 'network', 'internet', 'data center',
    'server room', 'fiber optic', 'wireless network',
    // 机器人和AI（结构复杂）
    'robot', 'artificial intelligence', 'machine learning', 'automation', 'robotics',
    'humanoid robot', 'cybernetics',
    // 其他科技主题（变化大）
    'virtual reality', 'augmented reality', '3d rendering', 'tech innovation',
    'digital transformation', 'smart technology', 'iot', 'blockchain'
  ];
  
  // 使用多个图片源，优先使用科技主题的图片
  // 注意：这里使用一些免费的图片API，如果需要更高质量的科技主题图片，
  // 建议使用Unsplash API（需要申请key）或其他专业的图片服务
  
  // 检查是否配置了Unsplash API Key
  const useUnsplash = UNSPLASH_ACCESS_KEY && UNSPLASH_ACCESS_KEY.trim() !== '';
  
  if (useUnsplash) {
    console.log('✅ 使用Unsplash API下载科技主题图片');
  } else {
    console.log('⚠️  Unsplash API Key未配置，使用备用图片源');
    console.log('   提示：访问 https://unsplash.com/developers 申请免费API Key');
  }
  
  // 下载缺失的图片
  for (let i = 0; i < missingIndices.length; i++) {
    const index = missingIndices[i];
    const filename = `captcha-${String(index).padStart(3, '0')}.jpg`;
    
    // 随机选择一个科技关键词
    const keyword = techKeywords[Math.floor(Math.random() * techKeywords.length)];
    
    try {
      if (useUnsplash) {
        // 优先使用Unsplash API
        await downloadImageFromUnsplash(keyword, filename);
        images.push(`/images/captcha/${filename}`);
        console.log(`✅ Downloaded: ${filename} (${keyword})`);
        
        // Unsplash免费版限制：每小时50次请求，每次请求间隔至少72ms
        // 我们使用600ms间隔以确保安全
        await new Promise(resolve => setTimeout(resolve, 600));
      } else {
        // 使用备用图片源
        const getImageUrl = () => {
          const sources = [
            `https://picsum.photos/300/150?random=${Math.floor(Math.random() * 1000000) + Date.now()}`,
            `https://picsum.photos/seed/tech${i + Date.now()}/300/150`,
            `https://picsum.photos/300/150?random=${Math.floor(Math.random() * 2000000) + Date.now() + 1000000}`,
          ];
          return sources[Math.floor(Math.random() * sources.length)];
        };
        
        const url = getImageUrl();
        await downloadImage(url, filename);
        images.push(`/images/captcha/${filename}`);
        await new Promise(resolve => setTimeout(resolve, 600));
      }
    } catch (error) {
      console.error(`❌ 下载失败 ${filename}:`, error.message);
      
      // 如果Unsplash失败，尝试使用备用源
      if (useUnsplash) {
        try {
          console.log(`   尝试使用备用图片源...`);
          const fallbackUrl = `https://picsum.photos/300/150?random=${Date.now() + i}`;
          await downloadImage(fallbackUrl, filename);
          images.push(`/images/captcha/${filename}`);
          await new Promise(resolve => setTimeout(resolve, 600));
        } catch (fallbackError) {
          console.error(`❌ 备用下载也失败 ${filename}:`, fallbackError.message);
        }
      }
    }
  }
  
  // 生成图片列表 JSON 文件
  const listPath = path.join(targetDir, 'images.json');
  
  // 读取所有已存在的图片文件
  const allExistingFiles = fs.readdirSync(targetDir)
    .filter(f => f.startsWith('captcha-') && f.endsWith('.jpg'))
    .sort();
  
  const allImages = allExistingFiles.map(f => `/images/captcha/${f}`);
  
  fs.writeFileSync(listPath, JSON.stringify(allImages, null, 2));
  console.log(`\n✅ 完成！本次下载 ${images.length} 张图片`);
  console.log(`📊 总计图片数量: ${allImages.length} 张`);
  console.log(`📄 图片列表已保存到: ${listPath}`);
}

// 执行下载（下载100张科技感验证码图片）
// 执行下载（下载到100张科技感验证码图片，不清空现有图片，只补充缺失的）
downloadImages(100, false).catch(console.error);
