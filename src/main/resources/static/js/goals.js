function isEnhanced() {
    return $('#randomizationGroup').text() === 'ENHANCED';
}

function loadOtherGoals(_callback) {
    $.ajax({
        method: "POST",
        url: "/goals/other-goals"
    }).done(function(goals) {
        _callback(goals);
    });
}

function populateOtherGoals() {
    let data = window.otherGoals;

    // goals are collapsed by default, but keep any that are currently expanded (e.g. one whose status was just updated)
    // expanded after the list is re-rendered
    let expandedGoalIds = $('#otherGoalsContainer .goal').filter(function() {
        return $(this).find('> .accordion-item > .accordion-collapse').hasClass('show');
    }).map(function() {
        return $(this).attr('data-extGoalId');
    }).get();

    let html = '';

    if (Array.isArray(data) && data.length > 0) {
        data.forEach(function(g, index) {
            let inProgress = g.achievementStatus === 'IN_PROGRESS';
            let c = inProgress ? 'active' : 'completed';
            let expanded = expandedGoalIds.includes(String(g.extGoalId));

            // goal info and actions, in an accordion headed by the goal and its status
            html += "<div class='col-12'>";
            html += "<div class='accordion goal' data-extGoalId='" + escapeHtml(g.extGoalId) + "'><div class='accordion-item'>";
            html += "<h2 class='accordion-header' id='goalHeading" + index + "'>";
            html += "<button class='accordion-button" + (expanded ? "" : " collapsed") + "' type='button' data-bs-toggle='collapse' data-bs-target='#goalCollapse" + index + "' aria-expanded='" + expanded + "' aria-controls='goalCollapse" + index + "'>";
            html += escapeHtml(g.referenceDisplay) + " (" + escapeHtml(g.achievementStatusLabel) + ")";
            html += "</button></h2>";
            html += "<div id='goalCollapse" + index + "' class='accordion-collapse collapse" + (expanded ? " show" : "") + "' aria-labelledby='goalHeading" + index + "'>";
            html += "<div class='accordion-body'>";
            html += "<p class='mb-0'><strong>Your goal:</strong> " + escapeHtml(g.goalText) + "</p>";
            html += "<p class='mb-0'><strong>Target completion date:</strong> " + toDateString(g.targetDate) + "</p>";
            html += "<p class='mb-0'><strong>Current status:</strong> <span class='" + c + "'>" + g.achievementStatusLabel + "</span></p>";
            html += "<div class='mt-4 d-flex justify-content-evenly'>";
            if (inProgress) {
                html += "<button class='btn button-primary markAchieved'>Mark Achieved</button>";
                html += "<button class='btn button-primary markNotAchieved'>Mark Not Achieved</button>";
            } else {
                html += "<button class='btn button-primary markInProgress'>Mark In Progress</button>";
            }
            html += "</div>";
            html += "<span class=\"note d-inline-block hidden mt-4\"></span>";
            html += "<div class='accordion mt-4 goalHistory'><div class='accordion-item'>";
            html += "<h2 class='accordion-header' id='flush-heading" + index + "'>";
            html += "<button class='accordion-button collapsed' type='button' data-bs-toggle='collapse' data-bs-target='#flush-collapse" + index + "' aria-expanded='false' aria-controls='flush-collapse" + index + "'>Goal History</button>";
            html += "</h2>";
            html += "<div id='flush-collapse" + index + "' class='accordion-collapse collapse' aria-labelledby='flush-heading" + index + "'>";
            html += "<div class='accordion-body'>";
            html += "<table class='table table-striped'>";
            html += "<thead><tr><th>Status</th><th>Date</th></tr></thead>";
            html += "<tbody>";
            if (g.history) {
                g.history.forEach(function(item) {
                    html += "<tr>";
                    html += "<td>" + item.achievementStatusLabel + "</td>";
                    html += "<td class='date'>" + toDateTimeString(item.createdDate) + "</td>";
                    html += "</tr>";
                });
            }
            html += "</tbody></table>";
            html += "</div></div></div></div>";       // goal history: body, collapse, item, accordion
            html += "</div></div></div></div></div>";  // goal: body, collapse, item, accordion, column
        });
    }

    $('#otherGoalsContainer').html(html);
}

function updateStatus(el, status) {
    let goal = $(el).closest('.goal');
    let extGoalId = $(goal).attr('data-extGoalId');
    let note = $(goal).find('.note');

    let data = {
        extGoalId: extGoalId,
        achievementStatus: status
    };

    $.ajax({
        method: "POST",
        url: "/goals/update-status",
        data: data
    }).done(function() {
        $(note).addClass('hidden');
        loadOtherGoals(function(otherGoals) {
            window.otherGoals = otherGoals;
            populateOtherGoals();
        });
    }).fail(function() {
        $(note).text("Error updating status - see logs for details.");
        $(note).removeClass('hidden');
        $(note).addClass("error");
    });
}

function updateBPGoal(bpGoalData, _callback) {
    let formData = new FormData();
    formData.append("systolicTarget", bpGoalData.systolicTarget);
    formData.append("diastolicTarget", bpGoalData.diastolicTarget);

    $.ajax({
        method: "POST",
        url: "/goals/update-bp",
        data: bpGoalData
    }).done(function(bpGoal, textStatus, jqXHR) {
        _callback(jqXHR.status, bpGoal);
    }).fail(function(jqXHR) {
        _callback(jqXHR.status);
    });
}

function enableDisableUpdateBPGoalButton() {
    let el = $('#bpContent .bpGoal');
    let systolic = $('#systolic').val();
    let diastolic = $('#diastolic').val();
    let origSystolic = $(el).attr('data-systolic');
    let origDiastolic = $(el).attr('data-diastolic');
    let changed = (systolic !== origSystolic || diastolic !== origDiastolic);

    let button = $('#updateBPGoal');
    let note = $('#updateNote');
    if (changed) {
        let pass = true;
        let messages = [];

        $(el).find('input').each(function() {
            let minStr = $(this).attr('data-min');
            let maxStr = $(this).attr('data-max');
            if (minStr !== '' && maxStr !== '') {   // validate as a number if either min and / or max is defined
                let label = $(this).attr('data-label');
                let valStr = $(this).val().trim();
                if (valStr === '') {
                    pass = false;
                    messages.push(label + ' is required.');
                    $(this).addClass('error');

                } else {
                    let val = parseInt(valStr);
                    let min = parseInt(minStr);
                    let max = parseInt(maxStr);
                    if (val < min || val > max) {
                        pass = false;
                        messages.push(label + ' must be between ' + min + ' and ' + max + '.');
                        $(this).addClass('error');
                    } else {
                        $(this).removeClass('error');
                    }
                }
            }
        });

        if (pass) {
            $(button).prop( "disabled", false );
            $(note).text('');
            $(note.removeClass('error'));
            $(note.removeClass('success'));

        } else {
            $(button).prop( "disabled", true );
            $(note).text(messages.join(' '));
            $(note).addClass('error');
        }

    } else {
        $(el).find('input').each(function() {
            $(this).removeClass('error');
        });
        $(button).prop( "disabled", true );
        $(note).text('');
        $(note.removeClass('error'));
        $(note.removeClass('success'));
    }
}

$(document).on('change', '#systolic, #diastolic', function() {
    enableDisableUpdateBPGoalButton();
});

$(document).on('click', '#updateBPGoal', function() {
    let container = $(this).closest('.bpGoal');

    let systolic = $('#systolic');
    let diastolic = $('#diastolic');

    let bpGoalData = {
        systolicTarget: $(systolic).val(),
        diastolicTarget: $(diastolic).val()
    };

    updateBPGoal(bpGoalData, function (status, bpGoal) {
        let note = $('#updateNote');
        if (status === 200) {  // verified updateBPGoal executes callback 'always'
            $(container).attr('data-systolic', bpGoal.systolicTarget);
            $(container).attr('data-diastolic', bpGoal.diastolicTarget);

            $(note).text("Goal updated successfully.");
            $(note).removeClass("error");
            $(note).addClass("success");

            $('#updateBPGoal').prop("disabled", true);

        } else {
            $(note).text("Error updating goal - see logs for details.");
            $(note).removeClass("success");
            $(note).addClass("error");
        }
    });
});

$(document).on('click', '.markInProgress:button', function() {
    updateStatus(this, 'IN_PROGRESS');
});

$(document).on('click', '.markAchieved:button', function() {
    updateStatus(this, 'ACHIEVED');
});

$(document).on('click', '.markNotAchieved:button', function() {
    updateStatus(this, 'NOT_ACHIEVED');
});

$(document).ready(function() {
    if (isEnhanced()) {
        loadOtherGoals(function(otherGoals) {
            window.otherGoals = otherGoals;
            populateOtherGoals();
        });
    }

    if ($('#preventContent').length > 0) {
        initPrevent();
    }
});

// ---------------------------------------------------------------------------
// PREVENT risk calculator

function initPrevent() {
    // FHIR-derived values are rendered with full precision (e.g. an averaged systolic of 128.333...), and missing
    // values are rendered as 0.0.  display missing values as blank and others rounded to one decimal place, but
    // remember the full-precision value so it's used whenever the user hasn't changed the field
    $('#preventForm .prevent-number').each(function() {
        let full = Number($(this).attr('value'));
        let display = (isNaN(full) || full === 0) ? '' : String(Math.round(full * 10) / 10);
        $(this).data('full', full).data('display', display);
    });

    resetPrevent();
}

function resetPrevent() {
    let container = $('#preventContent');

    // cancel any pending or in-flight calculation so it can't overwrite the restored defaults
    clearTimeout(preventTimer);
    preventRequestSeq++;
    preventLastKey = null;

    let sex = $(container).attr('data-default-sex');
    $('input[name="preventSex"]').prop('checked', false);
    if (sex !== '') {
        $('input[name="preventSex"][value="' + sex + '"]').prop('checked', true);
    }

    $('#preventForm .prevent-number').each(function() {
        $(this).val($(this).data('display'));
    });

    $('#preventForm .prevent-yesno input').each(function() {
        $(this).prop('checked', this.defaultChecked);
    });

    let defaultScores = getPreventDefaultScores();

    if (defaultScores.length > 0) {
        clearPreventValidation();
        showPreventScores(defaultScores, getPreventNumber($('#preventAge')));

    } else if (applyPreventAgeRules()) {
        validatePrevent();
        showPreventMessage('PREVENT can only be used for ages 30 – 79.', true);

    } else {
        validatePrevent();
        showPreventMessage('Some of your information could not be found in your health record or is outside the ' +
            'range PREVENT supports. Please complete the highlighted fields.', false);
    }
}

// returns the value to submit for a numeric field - the full-precision FHIR value if the user hasn't changed it
function getPreventNumber(el) {
    let valStr = $(el).val().trim();
    if (valStr === '') return NaN;
    return valStr === $(el).data('display') ? $(el).data('full') : Number(valStr);
}

// returns true if age is under 30 or over 79: PREVENT does not apply (30-year risk applies to ages 30-59 only; see showPreventScores)
function applyPreventAgeRules() {
    let age = getPreventNumber($('#preventAge'));
    return ! isNaN(age) && (age < 30 || age > 79);
}

function clearPreventValidation() {
    $('#preventForm .is-invalid').removeClass('is-invalid');
}

// returns true if all inputs are valid, marking any invalid fields
function validatePrevent() {
    let valid = true;
    clearPreventValidation();

    if ($('input[name="preventSex"]:checked').length === 0) {
        $('#preventSexGroup').addClass('is-invalid');
        valid = false;
    }

    $('#preventForm .prevent-number').each(function() {
        let val = getPreventNumber(this);
        let min = Number($(this).attr('min'));
        let max = Number($(this).attr('max'));
        if (isNaN(val) || val < min || val > max) {
            $(this).addClass('is-invalid');
            $(this).siblings('.invalid-feedback').text(isNaN(val) ?
                'Please enter a value.' :
                'Please enter a value between ' + min + ' and ' + max + '.');
            valid = false;
        }
    });

    return valid;
}

// returns the scores calculated from the health record at page load, as a list of { outcome, riskHorizon, score } objects
function getPreventDefaultScores() {
    return $('#preventDefaultScores li').map(function() {
        return {
            outcome: $(this).attr('data-outcome'),
            riskHorizon: $(this).attr('data-horizon'),
            score: parseFloat($(this).attr('data-score'))
        };
    }).get();
}

// returns a score as a whole number of tenths of a percent, exactly as displayed (e.g. 16.04 -> 160)
function toPreventTenths(score) {
    return Math.round(parseFloat(Number(score).toFixed(1)) * 10);
}

// scores is a list of { outcome, riskHorizon, score } objects; age is the age the scores were calculated for.
// where a score differs from the score calculated from the health record, the change is shown beneath it
function showPreventScores(scores, age) {
    let defaultScores = getPreventDefaultScores();
    $('#preventResult').removeClass('stale').addClass('has-scores');
    $('#preventRiskTable tbody td').each(function() {
        let outcome = $(this).closest('tr').attr('data-outcome');
        let horizon = $(this).attr('data-horizon');
        let match = scores.find(function(s) { return s.outcome === outcome && s.riskHorizon === horizon; });
        if (match) {
            $(this).text(Number(match.score).toFixed(1) + '%').removeClass('prevent-na');
            let base = defaultScores.find(function(s) { return s.outcome === outcome && s.riskHorizon === horizon; });
            let change = base ? toPreventTenths(match.score) - toPreventTenths(base.score) : 0;
            if (change !== 0) {
                let lower = change < 0;
                $('<span class="prevent-change"></span>')
                    .addClass(lower ? 'lower' : 'higher')
                    .append($('<i aria-hidden="true"></i>').addClass(lower ? 'fas fa-arrow-down' : 'fas fa-arrow-up'))
                    .append(document.createTextNode(' ' + (Math.abs(change) / 10).toFixed(1) + '%'))
                    .append($('<span class="visually-hidden"></span>').text(lower ?
                        ' lower than your health record' : ' higher than your health record'))
                    .appendTo(this);
            }
        } else if (horizon === 'THIRTY_YEAR' && age > 59) {
            $(this).text('Ages 30 – 59 only').addClass('prevent-na');
        } else {
            $(this).html('&mdash;').addClass('prevent-na');
        }
    });
    $('#preventResultNote').text('').removeClass('error');
}

function showPreventMessage(message, isError) {
    $('#preventResult').removeClass('stale has-scores');
    $('#preventRiskTable tbody td').html('&mdash;').addClass('prevent-na');
    $('#preventResultNote').text(message).toggleClass('error', isError);
}

// recalculation state: a pending (debounced) recalculation, a counter used to discard responses to superseded
// requests, and the inputs last sent to the server (so unchanged inputs aren't recalculated)
const PREVENT_INPUT_DELAY_MS = 500;
let preventTimer = null;
let preventRequestSeq = 0;
let preventLastKey = null;

// recalculates risk if all inputs are provided and valid; otherwise updates the results to reflect why it can't
function calculatePrevent() {
    clearTimeout(preventTimer);

    if (applyPreventAgeRules()) {
        preventRequestSeq++;        // discard any in-flight response
        preventLastKey = null;
        validatePrevent();
        showPreventMessage('PREVENT can only be used for ages 30 – 79.', true);
        return;
    }

    if ( ! validatePrevent() ) {
        preventRequestSeq++;        // discard any in-flight response
        preventLastKey = null;
        showPreventMessage('Please correct the highlighted fields.', true);
        return;
    }

    let data = {
        sex:$('input[name="preventSex"]:checked').val(),
        age: getPreventNumber($('#preventAge')),
        totalCholesterol: getPreventNumber($('#preventTotalCholesterol')),
        hdlCholesterol: getPreventNumber($('#preventHDL')),
        systolic: getPreventNumber($('#preventSystolic')),
        hasDiabetes: $('#preventHasDiabetes').is(':checked'),
        currentSmoker: $('#preventCurrentSmoker').is(':checked'),
        BMI: getPreventNumber($('#preventBMI')),
        eGFR: getPreventNumber($('#preventEGFR')),
        onHypertensionMedications: $('#preventOnHypertensionMedications').is(':checked'),
        onCholesterolMedications: $('#preventOnCholesterolMedications').is(':checked')
    };

    let key = JSON.stringify(data);
    if (key === preventLastKey) {
        return;     // these inputs have already been calculated (or are being calculated)
    }
    preventLastKey = key;
    let seq = ++preventRequestSeq;

    $('#preventResult').addClass('stale');
    $('#preventResultNote').text('').removeClass('error');

    $.ajax({
        method: "POST",
        url: "/goals/calculate-prevent-risk",
        data: data,
        dataType: "json"
    }).done(function(scores) {
        if (seq !== preventRequestSeq) return;      // superseded by a later change
        if (Array.isArray(scores) && scores.length > 0) {
            showPreventScores(scores, data.age);
        } else {
            showPreventMessage('Unable to calculate risk with the values provided. Please check your entries.', true);
        }
    }).fail(function(jqXHR) {
        if (seq !== preventRequestSeq) return;      // superseded by a later change
        preventLastKey = null;      // permit a retry with the same inputs
        showPreventMessage(jqXHR.status === 400 && jqXHR.responseText ?
            jqXHR.responseText :
            'Unable to calculate risk at this time. Please try again later.', true);
    });
}

// number fields: recalculate shortly after typing stops, so partially-typed values (e.g. the "6" in "65") aren't acted upon
$(document).on('input', '#preventForm .prevent-number', function() {
    $(this).removeClass('is-invalid');
    clearTimeout(preventTimer);
    preventTimer = setTimeout(calculatePrevent, PREVENT_INPUT_DELAY_MS);
});

// sex, switches, and number fields when they lose focus (or Enter is pressed): recalculate immediately
$(document).on('change', '#preventForm input', function() {
    if (this.name === 'preventSex') {
        $('#preventSexGroup').removeClass('is-invalid');
    }
    calculatePrevent();
});

$(document).on('submit', '#preventForm', function(e) {
    e.preventDefault();
    calculatePrevent();
});

$(document).on('click', '#preventReset', function() {
    resetPrevent();
});