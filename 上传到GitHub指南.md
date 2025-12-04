# 上传到 GitHub 指南

## 步骤 1: 在 GitHub 上创建新仓库

1. 登录 GitHub
2. 点击右上角的 "+" 号，选择 "New repository"
3. 填写仓库信息：
   - Repository name: `smart-course` (或你喜欢的名称)
   - Description: `智能课程学习系统 - Smart Course Learning System`
   - 选择 Public 或 Private
   - **不要**勾选 "Initialize this repository with a README"（因为我们已经有了）
4. 点击 "Create repository"

## 步骤 2: 添加远程仓库并推送

在项目根目录执行以下命令：

```bash
cd /Users/liuyue/Desktop/smart_course

# 添加所有文件到暂存区
git add .

# 创建初始提交
git commit -m "Initial commit: Smart Course Learning System"

# 添加远程仓库（替换 <your-username> 和 <repository-name>）
git remote add origin https://github.com/<your-username>/<repository-name>.git

# 或者使用 SSH（如果你配置了 SSH key）
# git remote add origin git@github.com:<your-username>/<repository-name>.git

# 推送到 GitHub
git branch -M main
git push -u origin main
```

## 步骤 3: 验证

访问你的 GitHub 仓库页面，确认所有文件都已上传。

## 注意事项

1. **敏感信息**: 确保 `.env` 文件已添加到 `.gitignore`，不会上传 API Key 等敏感信息
2. **大文件**: 如果上传失败，可能是文件太大，考虑使用 Git LFS
3. **上传目录**: `uploads/` 目录中的文件不会被上传（已在 .gitignore 中排除）

## 后续更新

以后更新代码时：

```bash
git add .
git commit -m "描述你的更改"
git push
```

