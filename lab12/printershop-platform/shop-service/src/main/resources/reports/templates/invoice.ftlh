<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" lang="uk">
<head>
    <meta charset="UTF-8"/>
    <title>Рахунок № ${doc.number}</title>
    <style type="text/css"><#include "styles.css"></style>
</head>
<body>
<div class="header">
    <div class="brand">Printershop</div>
    <h1>Рахунок № ${doc.number}</h1>
    <table class="meta">
        <tr><td>Клієнт:</td><td>${doc.customer}</td></tr>
        <tr><td>Дата замовлення:</td><td>${doc.orderDate} (${doc.zone})</td></tr>
        <tr><td>Дата формування:</td><td>${doc.issuedAt} (${doc.zone})</td></tr>
        <tr><td>Валюта:</td><td>${doc.currency}</td></tr>
    </table>
</div>
<table class="grid">
    <thead>
    <tr>
        <th class="num">№</th>
        <th>Товар</th>
        <th class="num">Кількість</th>
        <th class="num">Ціна</th>
        <th class="num">Сума</th>
    </tr>
    </thead>
    <tbody>
    <#list doc.lines as line>
    <tr>
        <td class="num">${line.position}</td>
        <td>${line.name}</td>
        <td class="num">${line.quantity}</td>
        <td class="num">${line.unitPrice}</td>
        <td class="num">${line.lineTotal}</td>
    </tr>
    </#list>
    </tbody>
</table>
<table class="summary">
    <tr><td>Проміжна сума</td><td class="num">${doc.subtotal}</td></tr>
    <tr><td>Знижка ${doc.discountPercent}%</td><td class="num">${doc.discountAmount}</td></tr>
    <tr class="total"><td>До сплати, ${doc.currency}</td><td class="num">${doc.total}</td></tr>
</table>
</body>
</html>
