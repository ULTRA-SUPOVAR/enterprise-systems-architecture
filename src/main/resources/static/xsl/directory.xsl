<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
    <xsl:output method="html" encoding="UTF-8" omit-xml-declaration="yes"/>
    <xsl:template match="/">
        <html lang="ru">
            <head>
                <meta charset="UTF-8"/>
                <meta name="viewport" content="width=device-width, initial-scale=1"/>
                <title>Справочник — REST API</title>
                <link rel="stylesheet" href="{substring-before(/*/links/departments, '/api/')}/css/app.css"/>
            </head>
            <body>
                <main class="page">
                    <header class="page-header"><div>
                        <p class="eyebrow">Структура компании · ЛР4</p>
                        <h1>Справочник организации</h1>
                    </div></header>
                    <nav class="form-actions" aria-label="Навигация">
                        <a class="button button-secondary" href="{/*/links/departments}?format=xml">Подразделения</a>
                        <a class="button button-secondary" href="{/*/links/employees}?format=xml">Сотрудники</a>
                    </nav>
                    <section class="card"><xsl:apply-templates select="/*"/></section>
                </main>
            </body>
        </html>
    </xsl:template>

    <xsl:template match="departments">
        <h2>Подразделения</h2>
        <xsl:choose>
            <xsl:when test="department">
                <div class="table-scroll"><table class="data-table">
                    <thead><tr><th>ID</th><th>Название</th><th>Описание</th><th>Родитель</th></tr></thead>
                    <tbody><xsl:for-each select="department"><tr>
                        <td><xsl:value-of select="id"/></td>
                        <td><a href="{links/self}?format=xml"><xsl:value-of select="name"/></a></td>
                        <td><xsl:value-of select="description"/></td>
                        <td><xsl:call-template name="parent-link"/></td>
                    </tr></xsl:for-each></tbody>
                </table></div>
            </xsl:when>
            <xsl:otherwise><p>Подразделений пока нет.</p></xsl:otherwise>
        </xsl:choose>
    </xsl:template>

    <xsl:template match="employees">
        <h2>Сотрудники</h2>
        <xsl:choose>
            <xsl:when test="employee">
                <div class="table-scroll"><table class="data-table">
                    <thead><tr><th>ID</th><th>ФИО</th><th>Email</th><th>Должность</th><th>Подразделение</th></tr></thead>
                    <tbody><xsl:for-each select="employee"><tr>
                        <td><xsl:value-of select="id"/></td>
                        <td><a href="{links/self}?format=xml"><xsl:value-of select="fullName"/></a></td>
                        <td><xsl:value-of select="email"/></td>
                        <td><xsl:value-of select="jobTitle"/></td>
                        <td><a href="{links/related}?format=xml">Подразделение №<xsl:value-of select="departmentId"/></a></td>
                    </tr></xsl:for-each></tbody>
                </table></div>
            </xsl:when>
            <xsl:otherwise><p>Сотрудников пока нет.</p></xsl:otherwise>
        </xsl:choose>
    </xsl:template>

    <xsl:template match="department">
        <h2><xsl:value-of select="name"/></h2>
        <dl>
            <dt>ID</dt><dd><xsl:value-of select="id"/></dd>
            <dt>Описание</dt><dd><xsl:value-of select="description"/></dd>
            <dt>Родитель</dt><dd><xsl:call-template name="parent-link"/></dd>
        </dl>
    </xsl:template>

    <xsl:template name="parent-link">
        <xsl:choose>
            <xsl:when test="string-length(links/related) &gt; 0">
                <a href="{links/related}?format=xml">Подразделение №<xsl:value-of select="parentId"/></a>
            </xsl:when>
            <xsl:otherwise>Корневая организация</xsl:otherwise>
        </xsl:choose>
    </xsl:template>

    <xsl:template match="employee">
        <h2><xsl:value-of select="fullName"/></h2>
        <dl>
            <dt>ID</dt><dd><xsl:value-of select="id"/></dd>
            <dt>Email</dt><dd><xsl:value-of select="email"/></dd>
            <dt>Должность</dt><dd><xsl:value-of select="jobTitle"/></dd>
            <dt>Подразделение</dt><dd><a href="{links/related}?format=xml">Подразделение №<xsl:value-of select="departmentId"/></a></dd>
        </dl>
    </xsl:template>

    <xsl:template match="error">
        <h2>Ошибка <xsl:value-of select="status"/></h2>
        <p><xsl:value-of select="message"/></p>
    </xsl:template>
</xsl:stylesheet>
