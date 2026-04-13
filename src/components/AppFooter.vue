<template>
  <footer class="app-footer">
    <div class="footer-shell">
      <div>
        <strong>财报智读</strong>
        <p>面向 A 股研究的财务解读与公司对比工作台</p>
      </div>
      <div class="footer-meta">
        <span>数据来源：本地同步市场数据</span>
        <span>适用范围：A 股 6 位代码</span>
      </div>
    </div>
  </footer>
</template>

<style scoped>
.app-footer {
  padding: 0 20px 20px;
}

.footer-shell {
  width: min(100%, var(--page-width));
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 22px;
  border-radius: 22px;
  border: 1px solid var(--color-border-light);
  background: rgba(255, 255, 255, 0.72);
  color: var(--color-text-secondary);
  box-shadow: var(--shadow-card);
}

.footer-shell strong {
  display: block;
  margin-bottom: 6px;
  color: var(--color-text-primary);
}

.footer-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  justify-content: flex-end;
  font-size: 0.94rem;
}

@media (max-width: 768px) {
  .app-footer {
    padding: 0 12px 18px;
  }

  .footer-shell {
    flex-direction: column;
    align-items: flex-start;
    padding: 18px;
  }

  .footer-meta {
    justify-content: flex-start;
  }
}
</style>
