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

    let html = '';

    if (Array.isArray(data) && data.length > 0) {
        data.forEach(function(g, index) {
            let inProgress = g.achievementStatus === 'IN_PROGRESS';
            let c = inProgress ? 'active' : 'completed';

            // goal info and actions
            html += "<div class='col-lg-6 mt-2'>";
            html += "<div class='card h-100 goal' data-extGoalId='" + escapeHtml(g.extGoalId) + "'>";
            html += "<div class='card-header fw-bold'>" + escapeHtml(g.referenceDisplay) + "</div>";
            html += "<div class='card-body'>";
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
            html += "<div class='accordion mt-4' id='goalHistory'><div class='accordion-item'>";
            html += "<h2 class='accordion-header' id='flush-heading" + index + "'></h2>";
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
            html += "</div></div></div></div></div></div></div>";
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

const PREVENT_OUTCOME_LABELS = {
    ASCVD: 'atherosclerotic cardiovascular disease (ASCVD)',
    CVD: 'total cardiovascular disease (CVD)',
    HEART_FAILURE: 'heart failure'
};

const PREVENT_HORIZON_LABELS = {
    TEN_YEAR: '10-year',
    THIRTY_YEAR: '30-year'
};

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

    $('#preventOutcome').val($(container).attr('data-default-outcome'));
    $('input[name="preventHorizon"][value="' + $(container).attr('data-default-horizon') + '"]').prop('checked', true);

    let sex = $(container).attr('data-default-sex');
    $('input[name="preventSex"]').prop('checked', false);
    if (sex !== '') {
        $('input[name="preventSex"][value="' + sex + '"]').prop('checked', true);
    }

    $('#preventForm .prevent-number').each(function() {
        $(this).val($(this).data('display'));
    });

    $('#preventForm input[type="checkbox"]').each(function() {
        $(this).prop('checked', this.defaultChecked);
    });

    applyPreventAgeRules();

    let defaultRiskStr = $(container).attr('data-default-risk');
    if (defaultRiskStr !== '') {
        clearPreventValidation();
        showPreventRisk(parseFloat(defaultRiskStr), $('#preventOutcome').val(), getPreventHorizon());

    } else {
        validatePrevent();
        showPreventMessage('Some of your information could not be found in your health record or is outside the ' +
            'range PREVENT supports. Please complete the highlighted fields and click Calculate.', false);
    }
}

function getPreventHorizon() {
    return $('input[name="preventHorizon"]:checked').val();
}

// returns the value to submit for a numeric field - the full-precision FHIR value if the user hasn't changed it
function getPreventNumber(el) {
    let valStr = $(el).val().trim();
    if (valStr === '') return NaN;
    return valStr === $(el).data('display') ? $(el).data('full') : Number(valStr);
}

// 30-59: 10- and 30-year horizons; 60-79: 10-year only; under 30 or over 79: PREVENT does not apply
function applyPreventAgeRules() {
    let age = getPreventNumber($('#preventAge'));
    let thirtyYear = $('#preventHorizon30');
    let note = $('#preventHorizonNote');
    let outOfRange = ! isNaN(age) && (age < 30 || age > 79);

    if ( ! isNaN(age) && age > 59 ) {
        if ($(thirtyYear).is(':checked')) {
            $('#preventHorizon10').prop('checked', true);
        }
        $(thirtyYear).prop('disabled', true);
        $(note).text(age <= 79 ? '30-year risk is available for ages 30 – 59.' : '');

    } else {
        $(thirtyYear).prop('disabled', false);
        $(note).text('');
    }

    $('#preventCalculate').prop('disabled', outOfRange);
    $('#preventHorizon10').prop('disabled', outOfRange);
    if (outOfRange) {
        $(thirtyYear).prop('disabled', true);
    }

    return outOfRange;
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

function showPreventRisk(risk, outcome, horizon) {
    $('#preventResult').removeClass('stale');
    $('#preventRiskValue').text(risk.toFixed(1) + '%');
    $('#preventRiskLabel').text(PREVENT_HORIZON_LABELS[horizon] + ' risk of ' + PREVENT_OUTCOME_LABELS[outcome]);
    $('#preventResultNote').text('').removeClass('error');
}

function showPreventMessage(message, isError) {
    $('#preventResult').removeClass('stale');
    $('#preventRiskValue').html('&mdash;');
    $('#preventRiskLabel').text('');
    $('#preventResultNote').text(message).toggleClass('error', isError);
}

function markPreventStale() {
    if ($('#preventRiskLabel').text() !== '') {     // a risk is currently displayed
        $('#preventResult').addClass('stale');
        $('#preventResultNote').text('Your inputs have changed. Click Calculate to update.').removeClass('error');
    } else {
        $('#preventResultNote').text('Click Calculate to see your estimated risk.').removeClass('error');
    }
}

function calculatePrevent() {
    if (applyPreventAgeRules()) {
        validatePrevent();
        showPreventMessage('PREVENT can only be used for ages 30 – 79.', true);
        return;
    }

    if ( ! validatePrevent() ) {
        showPreventMessage('Please correct the highlighted fields.', true);
        return;
    }

    let outcome = $('#preventOutcome').val();
    let horizon = getPreventHorizon();

    let data = {
        outcome: outcome,
        riskHorizon: horizon,
        sex: $('input[name="preventSex"]:checked').val(),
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

    let button = $('#preventCalculate');
    $(button).prop('disabled', true);

    $.ajax({
        method: "POST",
        url: "/goals/calculate-prevent-risk",
        data: data,
        dataType: "json"
    }).done(function(risk) {
        showPreventRisk(parseFloat(risk), outcome, horizon);
    }).fail(function(jqXHR) {
        showPreventMessage(jqXHR.status === 400 && jqXHR.responseText ?
            jqXHR.responseText :
            'Unable to calculate risk at this time. Please try again later.', true);
    }).always(function() {
        applyPreventAgeRules();     // re-enables the Calculate button unless age is out of range
    });
}

// age rules are applied on 'change' (not 'input') so partially-typed ages (e.g. the "6" in "65") aren't acted upon
$(document).on('change', '#preventAge', function() {
    if (applyPreventAgeRules()) {
        validatePrevent();
        showPreventMessage('PREVENT can only be used for ages 30 – 79.', true);
    }
});

$(document).on('input change', '#preventForm input, #preventForm select', function() {
    if (this.id === 'preventAge' && $('#preventCalculate').prop('disabled')) {
        return;     // age is currently out of range; the age 'change' handler above manages state until it's corrected
    }
    $(this).removeClass('is-invalid');
    if (this.name === 'preventSex') {
        $('#preventSexGroup').removeClass('is-invalid');
    }
    markPreventStale();
});

$(document).on('submit', '#preventForm', function(e) {
    e.preventDefault();
    calculatePrevent();
});

$(document).on('click', '#preventReset', function() {
    resetPrevent();
});