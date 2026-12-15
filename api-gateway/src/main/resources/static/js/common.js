(function () {
  'use strict';

  var STUDENT_KEY = 'codecraft.studentId';
  var TUTOR_KEY = 'codecraft.tutorKey';
  var STUDENT_ID_PATTERN = /^[A-Za-z0-9._@-]{2,40}$/;

  function readStorage(storage, key) {
    try {
      return storage.getItem(key);
    } catch (e) {
      return null;
    }
  }

  function writeStorage(storage, key, value) {
    try {
      if (value === null) {
        storage.removeItem(key);
      } else {
        storage.setItem(key, value);
      }
    } catch (e) {
    }
  }

  window.getStudentId = function () {
    return readStorage(localStorage, STUDENT_KEY);
  };

  window.setStudentId = function (id) {
    writeStorage(localStorage, STUDENT_KEY, id);
  };

  window.isValidStudentId = function (id) {
    return STUDENT_ID_PATTERN.test(id || '');
  };

  window.getTutorKey = function () {
    return readStorage(sessionStorage, TUTOR_KEY);
  };

  window.setTutorKey = function (key) {
    writeStorage(sessionStorage, TUTOR_KEY, key);
  };

  window.readDraft = function (name) {
    return readStorage(localStorage, 'codecraft.draft.' + name);
  };

  window.saveDraft = function (name, text) {
    writeStorage(localStorage, 'codecraft.draft.' + name, text);
  };

  window.esc = function (value) {
    return String(value === null || value === undefined ? '' : value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  };

  window.formatTime = function (iso) {
    if (!iso) {
      return '';
    }
    var date = new Date(iso);
    return isNaN(date.getTime()) ? '' : date.toLocaleString();
  };

  window.debounce = function (fn, ms) {
    var timer = null;
    return function () {
      var args = arguments;
      clearTimeout(timer);
      timer = setTimeout(function () {
        fn.apply(null, args);
      }, ms);
    };
  };

  window.capitalise = function (text) {
    var lower = String(text || '').toLowerCase().replace(/_/g, ' ');
    return lower.charAt(0).toUpperCase() + lower.slice(1);
  };

  window.difficultyBadge = function (difficulty) {
    var label = String(difficulty || '').toLowerCase();
    return '<span class="badge ' + window.esc(label) + '">' + window.esc(window.capitalise(difficulty)) + '</span>';
  };

  window.verdictBadge = function (verdict) {
    if (verdict === 'PASSED') {
      return '<span class="badge good">Passed</span>';
    }
    if (verdict === 'COMPILE_ERROR') {
      return '<span class="badge bad">Did not compile</span>';
    }
    return '<span class="badge warn">Not yet</span>';
  };

  window.renderTheory = function (text) {
    var parts = String(text || '').replace(/\r\n/g, '\n').split(/^```[^\n]*$/m);
    return parts.map(function (part, index) {
      if (index % 2 === 1) {
        return '<pre class="code-sample"><code>' + window.esc(part.replace(/^\n|\n$/g, '')) + '</code></pre>';
      }
      return part.split(/\n\s*\n/).map(function (paragraph) {
        var trimmed = paragraph.trim();
        if (!trimmed) {
          return '';
        }
        return '<p>' + window.esc(trimmed).replace(/`([^`]+)`/g, '<code>$1</code>') + '</p>';
      }).join('');
    }).join('');
  };

  function ApiError(status, message, fieldErrors) {
    var error = new Error(message);
    error.name = 'ApiError';
    error.status = status;
    error.fieldErrors = fieldErrors || null;
    return error;
  }

  window.api = async function (path, options) {
    options = options || {};
    var headers = { Accept: 'application/json' };
    var body;
    if (options.body !== undefined) {
      headers['Content-Type'] = 'application/json';
      body = JSON.stringify(options.body);
    }
    if (options.tutor) {
      headers['X-Tutor-Key'] = options.tutorKey || window.getTutorKey() || '';
    }

    var response;
    try {
      response = await fetch('/api' + path, { method: options.method || 'GET', headers: headers, body: body });
    } catch (networkError) {
      throw ApiError(0, 'Cannot reach the server. Is the api-gateway running on port 8080?');
    }

    var text = await response.text();
    var data = null;
    if (text) {
      try {
        data = JSON.parse(text);
      } catch (parseError) {
        data = null;
      }
    }

    if (!response.ok) {
      var message = data && data.message;
      if (!message && (response.status === 503 || response.status === 502 || response.status === 504)) {
        message = 'A service is not running yet. Wait a few seconds, or check the Eureka dashboard at http://localhost:8761.';
      }
      if (!message && response.status === 404) {
        message = 'Not found.';
      }
      throw ApiError(response.status, message || 'Request failed (HTTP ' + response.status + ').', data && data.fieldErrors);
    }
    return data;
  };

  window.showError = function (el, error) {
    var html = '<strong>' + window.esc(error && error.message ? error.message : String(error)) + '</strong>';
    if (error && error.fieldErrors) {
      html += '<ul>' + Object.keys(error.fieldErrors).map(function (field) {
        return '<li>' + window.esc(field) + ': ' + window.esc(error.fieldErrors[field]) + '</li>';
      }).join('') + '</ul>';
    }
    el.className = 'alert bad';
    el.innerHTML = html;
    el.hidden = false;
  };

  window.showNotice = function (el, kind, text) {
    el.className = 'alert ' + kind;
    el.textContent = text;
    el.hidden = false;
  };

  window.hideEl = function (el) {
    el.hidden = true;
  };

  window.renderNav = function (active, onStudentChange) {
    var host = document.getElementById('nav');
    if (!host) {
      return;
    }
    var links = [['index.html', 'Lessons'], ['tutor.html', 'Tutor']];
    var items = links.map(function (link) {
      var current = link[0] === active ? ' aria-current="page"' : '';
      return '<a href="' + link[0] + '"' + current + '>' + link[1] + '</a>';
    }).join('');

    host.innerHTML =
      '<header class="nav"><div class="nav-inner">' +
      '<a class="brand" href="index.html">Code<span>Craft</span></a>' +
      '<nav class="nav-links" aria-label="Main">' + items + '</nav>' +
      '<div class="student" id="student-box"></div>' +
      '</div></header>';
    drawStudentBox(onStudentChange);
  };

  function drawStudentBox(onStudentChange) {
    var box = document.getElementById('student-box');
    var id = window.getStudentId();
    if (id) {
      box.innerHTML = '<span>Student: <strong id="student-id">' + window.esc(id) + '</strong></span>' +
        '<button type="button" class="btn small ghost" id="student-change">Change</button>';
      document.getElementById('student-change').addEventListener('click', function () {
        window.setStudentId(null);
        drawStudentBox(onStudentChange);
        document.getElementById('student-input').focus();
        if (onStudentChange) {
          onStudentChange(null);
        }
      });
      return;
    }
    box.innerHTML =
      '<form id="student-form" novalidate>' +
      '<label class="sr-only" for="student-input">Your student ID</label>' +
      '<input type="text" id="student-input" placeholder="Your student ID, e.g. 10899999" autocomplete="off" maxlength="40">' +
      '<button type="submit" class="btn small primary">Save</button>' +
      '</form><span class="hint" id="student-hint">Release 1 has no passwords: your ID only labels your submissions.</span>';
    document.getElementById('student-form').addEventListener('submit', function (event) {
      event.preventDefault();
      var value = document.getElementById('student-input').value.trim();
      var hint = document.getElementById('student-hint');
      if (!window.isValidStudentId(value)) {
        hint.textContent = 'Use 2 to 40 letters, digits or . _ @ -';
        hint.style.color = 'var(--bad)';
        return;
      }
      window.setStudentId(value.toLowerCase());
      drawStudentBox(onStudentChange);
      if (onStudentChange) {
        onStudentChange(value.toLowerCase());
      }
    });
  }
})();
