<template>
  <footer class="app-footer">
    <div class="footer-links">
      <a href="#">关于我们</a>
      <a href="#">免责声明</a>
      <a href="#">研究方法</a>
      <a href="#">联系我们</a>
      <a href="#">API接口</a>
    </div>
    <strong>财报智读 <span>FINANCIAL INTELLIGENCE</span></strong>
    <p>© 2024 财报智读 Financial Intelligence Editorial. All rights reserved.</p>
  </footer>
</template>

<style scoped>
.app-footer {
  margin-top: auto;
  padding: 54px 20px 46px;
  border-top: 1px solid var(--color-border-light);
  text-align: center;
  color: var(--color-text-muted);
  background: #f3f6fa;
}

.footer-links {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 34px;
  margin-bottom: 24px;
}

.footer-links a {
  color: var(--color-text-secondary);
  font-size: 13px;
}

strong {
  display: block;
  margin-bottom: 14px;
  color: var(--color-primary);
  font-size: 18px;
  letter-spacing: 0.08em;
}

strong span {
  color: #7da8cb;
  font-size: 12px;
}

p {
  margin: 0;
  font-size: 12px;
}
</style>
