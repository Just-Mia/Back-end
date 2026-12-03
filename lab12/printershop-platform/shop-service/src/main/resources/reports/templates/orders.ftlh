<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" lang="uk">
<head>
    <meta charset="UTF-8"/>
    <title>Звіт про замовлення</title>
    <style type="text/css"><#include "styles.css"></style>
</head>
<body>
<div class="header">
    <div class="brand">Printershop</div>
    <h1>Звіт про замовлення</h1>
    <table class="meta">
        <tr><td>Сформовано:</td><td>${doc.generatedAt} (${doc.zone})</td></tr>
        <tr><td>Усього замовлень:</td><td>${doc.totalCount}</td></tr>
    </table>
</div>
<table class="grid">
    <thead>
    <tr>
        <th class="num">№</th>
        <th>Клієнт</th>
        <th>Створено</th>
        <th class="num">Позицій</th>
        <th class="num">Одиниць</th>
    </tr>
    </thead>
    <tbody>
    <#list doc.rows as row>
    <tr>
        <td class="num">${row.id}</td>
        <td>${row.customer}</td>
        <td>${row.createdAt}</td>
        <td class="num">${row.positions}</td>
        <td class="num">${row.units}</td>
    </tr>
    </#list>
    </tbody>
</table>
</body>
</html>
