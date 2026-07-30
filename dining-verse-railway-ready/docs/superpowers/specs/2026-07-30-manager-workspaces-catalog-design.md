# Manager Workspaces and Catalog Management Design

## Goal

Replace the long scrolling manager dashboard with separate workspaces and add period-based analytics plus manager-controlled menu and table catalogs.

## Navigation

The manager page uses a fixed sidebar with Overview, Sales Analytics, Staff Performance, Menu Management, Table Management, Payment History, and Staff Management. Only one workspace is visible at a time. Mobile uses a drawer and bottom navigation.

## Analytics

Today, Yesterday, Day, Week, and Month filters control Peak Sales & Distribution, Sales by Menu Category, Top Selling Menu Items, summary metrics, and staff performance date ranges. Daily periods use hourly points, week uses Monday-Sunday daily points, and month uses daily points. Only completed payments count as sales.

## Menu Management

Managers can list, add, edit, upload an image for, hide, and restore menu items. Hiding uses `available=false` so historical order records remain valid. Waiter menu polling refreshes every 10 seconds.

## Table Management

Managers can list, add, edit, disable, and restore tables. Tables use soft deletion through an `active` flag. Occupied or actively reserved tables cannot be disabled. Waiter and cashier table APIs return only active tables.

## Images

Uploaded menu images are saved under `uploads/menu-images` and served at `/uploads/menu-images/**`. JPG, JPEG, PNG, and WEBP are accepted.

## Persistence

The data initializer only creates missing default tables and menu items. It never overwrites manager edits or reactivates hidden records.
