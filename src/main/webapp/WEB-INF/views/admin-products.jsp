<%@ page contentType="text/html;charset=UTF-8" %><%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Admin | ShopSphere Inventory</title><link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css"></head><body>
<nav><a class="brand" href="${pageContext.request.contextPath}/products">ShopSphere Admin</a><div><a href="${pageContext.request.contextPath}/admin/orders">Manage orders</a><a href="${pageContext.request.contextPath}/products">Storefront</a><form method="post" action="${pageContext.request.contextPath}/logout" class="inline"><input type="hidden" name="_csrf" value="${csrfToken}"><button class="link-button">Logout</button></form></div></nav>
<main class="container"><h1>Inventory Management</h1><c:if test="${not empty error}"><div class="alert"><c:out value="${error}"/></div></c:if>
<section class="admin-form"><h2><c:choose><c:when test="${not empty editingProduct}">Edit product #${editingProduct.id}</c:when><c:otherwise>Add a product</c:otherwise></c:choose></h2>
<form class="admin-form" method="post" action="${pageContext.request.contextPath}/admin/products"><input type="hidden" name="_csrf" value="${csrfToken}">
<c:choose><c:when test="${not empty editingProduct}"><input type="hidden" name="action" value="update"><input type="hidden" name="id" value="${editingProduct.id}"></c:when><c:otherwise><input type="hidden" name="action" value="create"></c:otherwise></c:choose>
<label>Name<input name="name" maxlength="150" value="<c:out value='${editingProduct.name}'/>" required></label>
<label>Description<textarea name="description" maxlength="500"><c:out value="${editingProduct.description}"/></textarea></label>
<label>Price (₹)<input name="price" type="number" min="0.01" max="99999999.99" step="0.01" value="${editingProduct.price}" required></label>
<label>Stock<input name="stock" type="number" min="0" max="1000000" step="1" value="${editingProduct.stock}" required></label>
<label>Category<input name="category" maxlength="80" value="<c:out value='${editingProduct.category}'/>" required></label>
<label>Image URL<input name="imageUrl" type="url" maxlength="500" value="<c:out value='${editingProduct.imageUrl}'/>"></label>
<button class="primary"><c:choose><c:when test="${not empty editingProduct}">Save changes</c:when><c:otherwise>Add product</c:otherwise></c:choose></button>
<c:if test="${not empty editingProduct}"><a href="${pageContext.request.contextPath}/admin/products">Cancel edit</a></c:if></form></section>
<div class="table-wrap"><table><thead><tr><th>ID</th><th>Name</th><th>Price</th><th>Stock</th><th>Category</th><th>Actions</th></tr></thead><tbody>
<c:forEach var="p" items="${products}"><tr><td>${p.id}</td><td><c:out value="${p.name}"/></td><td>₹<c:out value="${p.price}"/></td><td><c:out value="${p.stock}"/></td><td><c:out value="${p.category}"/></td><td><a href="${pageContext.request.contextPath}/admin/products?edit=${p.id}">Edit</a>
<form method="post" action="${pageContext.request.contextPath}/admin/products" class="inline" onsubmit="return confirm('Delete this product?')"><input type="hidden" name="_csrf" value="${csrfToken}"><input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="${p.id}"><button class="danger">Archive</button></form></td></tr></c:forEach>
</tbody></table></div></main></body></html>
