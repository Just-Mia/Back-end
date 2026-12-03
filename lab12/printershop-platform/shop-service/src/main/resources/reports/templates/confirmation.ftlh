<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" lang="uk">
<head>
    <meta charset="UTF-8"/>
    <title>Підтвердження замовлення № ${doc.number}</title>
    <style type="text/css"><#include "styles.css"></style>
</head>
<body>
<div class="header">
    <div class="brand">Printershop</div>
    <h1>Підтвердження замовлення № ${doc.number}</h1>
    <table class="meta">
        <tr><td>Клієнт:</td><td>${doc.customer}</td></tr>
        <tr><td>Замовлення створено:</td><td>${doc.orderDate} (${doc.zone})</td></tr>
        <tr><td>Підтвердження сформовано:</td><td>${doc.issuedAt} (${doc.zone})</td></tr>
    </table>
</div>
<table class="grid">
    <thead>
    <tr>
        <th>Товар</th>
        <th class="num">Кількість</th>
        <th class="num">Сума</th>
    </tr>
    </thead>
    <tbody>
    <#list doc.lines as line>
    <tr>
        <td>${line.name}</td>
        <td class="num">${line.quantity}</td>
        <td class="num">${line.lineTotal}</td>
    </tr>
    </#list>
    </tbody>
</table>
<table class="summary">
    <tr class="total"><td>Разом, ${doc.currency}</td><td class="num">${doc.total}</td></tr>
</table>
<p class="note">Документ сформовано</p>
</body>
</html>
