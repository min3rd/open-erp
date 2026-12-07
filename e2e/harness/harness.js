(function () {
  'use strict';

  var RECORDS = [
    { key: 'emp-001', name: 'An Pham', status: 'active', owner: 'Team A' },
    { key: 'emp-002', name: 'Binh Tran', status: 'inactive', owner: 'Team B' },
    { key: 'emp-003', name: 'Chi Le', status: 'active', owner: 'Team A' },
    { key: 'emp-004', name: 'Dung Vo', status: 'active', owner: 'Team C' },
    { key: 'emp-005', name: 'Giang Do', status: 'inactive', owner: 'Team B' },
    { key: 'emp-006', name: 'Ha Nguyen', status: 'active', owner: 'Team C' },
    { key: 'emp-007', name: 'Hung Bui', status: 'active', owner: 'Team A' },
    { key: 'emp-008', name: 'Khanh Ho', status: 'inactive', owner: 'Team B' },
    { key: 'emp-009', name: 'Lan Pham', status: 'active', owner: 'Team C' },
    { key: 'emp-010', name: 'Minh Tran', status: 'active', owner: 'Team A' },
    { key: 'emp-011', name: 'Nam Le', status: 'inactive', owner: 'Team B' },
    { key: 'emp-012', name: 'Oanh Vo', status: 'active', owner: 'Team C' },
    { key: 'emp-013', name: 'Phuc Do', status: 'active', owner: 'Team A' },
    { key: 'emp-014', name: 'Quyen Nguyen', status: 'inactive', owner: 'Team B' },
    { key: 'emp-015', name: 'Son Bui', status: 'active', owner: 'Team C' },
    { key: 'emp-016', name: 'Trang Ho', status: 'active', owner: 'Team A' },
    { key: 'emp-017', name: 'Tuan Pham', status: 'inactive', owner: 'Team B' },
    { key: 'emp-018', name: 'Uyen Tran', status: 'active', owner: 'Team C' },
    { key: 'emp-019', name: 'Viet Le', status: 'inactive', owner: 'Team B' },
    { key: 'emp-020', name: 'Yen Vo', status: 'inactive', owner: 'Team A' },
  ];

  var state = {
    records: RECORDS.slice(),
    status: 'all',
    search: '',
    sort: 'asc',
    pageSize: 20,
    page: 1,
    contextKey: null,
    drawerKey: null,
  };

  var elements = {
    root: document.getElementById('s19-harness-root'),
    status: document.getElementById('s19-harness-filter-status'),
    search: document.getElementById('s19-harness-search'),
    pageSize: document.getElementById('s19-harness-page-size'),
    sort: document.getElementById('s19-harness-btn-sort-name'),
    openDrawer: document.getElementById('s19-harness-btn-open-drawer'),
    scroll: document.getElementById('s19-harness-table-scroll'),
    body: document.getElementById('s19-harness-table-body'),
    empty: document.getElementById('s19-harness-empty-state'),
    pageLabel: document.getElementById('s19-harness-page-label'),
    rowCount: document.getElementById('s19-harness-row-count'),
    prev: document.getElementById('s19-harness-page-prev'),
    next: document.getElementById('s19-harness-page-next'),
    drawer: document.getElementById('s19-harness-drawer'),
    drawerInput: document.getElementById('s19-harness-drawer-input-name'),
    drawerForm: document.getElementById('s19-harness-drawer-form'),
    drawerSave: document.getElementById('s19-harness-drawer-save'),
    drawerClose: document.getElementById('s19-harness-drawer-close'),
    drawerCancel: document.getElementById('s19-harness-drawer-cancel'),
    toast: document.getElementById('s19-harness-toast'),
    menu: document.getElementById('s19-harness-context-menu'),
    menuEdit: document.getElementById('s19-harness-context-edit'),
    menuDelete: document.getElementById('s19-harness-context-delete'),
    mobileNavButton: document.getElementById('s19-harness-btn-mobile-nav'),
    mobileNav: document.getElementById('s19-harness-mobile-nav'),
  };

  var toastTimer = null;

  function filteredRecords() {
    var search = state.search.trim().toLowerCase();
    var rows = state.records.filter(function (record) {
      if (state.status !== 'all' && record.status !== state.status) {
        return false;
      }
      if (search && record.name.toLowerCase().indexOf(search) === -1) {
        return false;
      }
      return true;
    });
    rows.sort(function (left, right) {
      var comparison = left.name.localeCompare(right.name);
      return state.sort === 'asc' ? comparison : -comparison;
    });
    return rows;
  }

  function pageRows(rows) {
    var totalPages = Math.max(1, Math.ceil(rows.length / state.pageSize));
    if (state.page > totalPages) {
      state.page = totalPages;
    }
    var start = (state.page - 1) * state.pageSize;
    return {
      rows: rows.slice(start, start + state.pageSize),
      totalPages: totalPages,
    };
  }

  function render() {
    var rows = filteredRecords();
    var page = pageRows(rows);

    elements.body.textContent = '';
    page.rows.forEach(function (record) {
      var tr = document.createElement('tr');
      tr.id = 's19-harness-row-' + record.key;
      tr.setAttribute('data-key', record.key);

      var nameCell = document.createElement('td');
      nameCell.id = 's19-harness-cell-' + record.key + '-name';
      nameCell.textContent = record.name;

      var statusCell = document.createElement('td');
      statusCell.id = 's19-harness-cell-' + record.key + '-status';
      var badge = document.createElement('span');
      badge.id = 's19-harness-badge-' + record.key + '-status';
      badge.className = 'badge badge-' + record.status;
      badge.textContent = record.status;
      statusCell.appendChild(badge);

      var ownerCell = document.createElement('td');
      ownerCell.id = 's19-harness-cell-' + record.key + '-owner';
      ownerCell.textContent = record.owner;

      var actionCell = document.createElement('td');
      actionCell.id = 's19-harness-cell-' + record.key + '-actions';
      var action = document.createElement('button');
      action.id = 's19-harness-row-actions-' + record.key;
      action.type = 'button';
      action.className = 'button row-action';
      action.textContent = 'Edit';
      action.addEventListener('click', function (event) {
        event.stopPropagation();
        var rect = action.getBoundingClientRect();
        openContextMenu(rect.left, rect.bottom + 2, record.key);
      });
      actionCell.appendChild(action);

      tr.appendChild(nameCell);
      tr.appendChild(statusCell);
      tr.appendChild(ownerCell);
      tr.appendChild(actionCell);
      tr.addEventListener('contextmenu', function (event) {
        event.preventDefault();
        openContextMenu(event.clientX, event.clientY, record.key);
      });
      elements.body.appendChild(tr);
    });

    elements.empty.hidden = rows.length !== 0;
    elements.pageLabel.textContent = 'Page ' + state.page + ' / ' + page.totalPages;
    elements.rowCount.textContent = rows.length + ' rows';
    elements.prev.disabled = state.page <= 1;
    elements.next.disabled = state.page >= page.totalPages;
    elements.sort.setAttribute('aria-sort', state.sort === 'asc' ? 'ascending' : 'descending');
  }

  function showToast(message) {
    elements.toast.textContent = message;
    elements.toast.hidden = false;
    if (toastTimer) {
      window.clearTimeout(toastTimer);
    }
    toastTimer = window.setTimeout(function () {
      elements.toast.hidden = true;
    }, 10_000);
  }

  function openContextMenu(x, y, key) {
    state.contextKey = key;
    elements.menu.hidden = false;
    var width = elements.menu.offsetWidth || 160;
    var height = elements.menu.offsetHeight || 88;
    var left = Math.max(4, Math.min(x, window.innerWidth - width - 4));
    var top = Math.max(4, Math.min(y, window.innerHeight - height - 4));
    elements.menu.style.left = left + 'px';
    elements.menu.style.top = top + 'px';
  }

  function closeContextMenu() {
    elements.menu.hidden = true;
    state.contextKey = null;
  }

  function openDrawer(key) {
    var targetKey = key || state.contextKey;
    var record = state.records.find(function (entry) {
      return entry.key === targetKey;
    });
    if (!record) {
      var visible = filteredRecords();
      record = visible.length ? visible[0] : null;
    }
    state.drawerKey = record ? record.key : null;
    elements.drawerInput.value = record ? record.name : '';
    elements.drawer.hidden = false;
    elements.drawerInput.focus();
    closeContextMenu();
  }

  function closeDrawer() {
    elements.drawer.hidden = true;
    state.drawerKey = null;
  }

  elements.status.addEventListener('change', function () {
    state.status = elements.status.value;
    state.page = 1;
    render();
  });

  elements.search.addEventListener('input', function () {
    state.search = elements.search.value;
    state.page = 1;
    render();
  });

  elements.pageSize.addEventListener('change', function () {
    state.pageSize = Number(elements.pageSize.value) || 20;
    state.page = 1;
    render();
  });

  elements.sort.addEventListener('click', function () {
    state.sort = state.sort === 'asc' ? 'desc' : 'asc';
    render();
  });

  elements.openDrawer.addEventListener('click', function () {
    openDrawer(null);
  });

  elements.prev.addEventListener('click', function () {
    if (state.page > 1) {
      state.page -= 1;
      render();
    }
  });

  elements.next.addEventListener('click', function () {
    state.page += 1;
    render();
  });

  elements.drawerForm.addEventListener('submit', function (event) {
    event.preventDefault();
    var record = state.records.find(function (entry) {
      return entry.key === state.drawerKey;
    });
    if (record) {
      var nextName = elements.drawerInput.value.trim();
      if (nextName) {
        record.name = nextName;
      }
    }
    closeDrawer();
    render();
    showToast('Saved');
  });

  elements.drawerClose.addEventListener('click', closeDrawer);
  elements.drawerCancel.addEventListener('click', closeDrawer);

  elements.menuEdit.addEventListener('click', function () {
    var key = state.contextKey;
    closeContextMenu();
    openDrawer(key);
  });

  elements.menuDelete.addEventListener('click', function () {
    var key = state.contextKey;
    state.records = state.records.filter(function (record) {
      return record.key !== key;
    });
    closeContextMenu();
    render();
    showToast('Deleted');
  });

  elements.mobileNavButton.addEventListener('click', function () {
    var opening = elements.mobileNav.hidden;
    elements.mobileNav.hidden = !opening;
    elements.mobileNavButton.setAttribute('aria-expanded', opening ? 'true' : 'false');
  });

  document.addEventListener('click', function (event) {
    if (!elements.menu.hidden && !elements.menu.contains(event.target)) {
      closeContextMenu();
    }
  });

  document.addEventListener('keydown', function (event) {
    if (event.key === 'Escape') {
      closeContextMenu();
      closeDrawer();
    }
  });

  window.addEventListener('resize', function () {
    closeContextMenu();
  });

  render();
})();
