(function () {
  const saved = localStorage.getItem('expenseflow_theme');
  if (saved === 'dark') {
    document.body.classList.add('dark');
  }
})();

function toggleTheme() {
  document.body.classList.toggle('dark');
  const isDark = document.body.classList.contains('dark');
  localStorage.setItem('expenseflow_theme', isDark ? 'dark' : 'light');
  if (typeof window.onThemeChange === 'function') {
    window.onThemeChange(isDark);
  }
}
