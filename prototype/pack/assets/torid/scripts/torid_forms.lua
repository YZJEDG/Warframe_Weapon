local default = require("tacz_default_state_machine_v2")
local FORM_TRACK = default.static_track_top.value
local form = {}
local M = setmetatable({}, {__index = default})

local function play(context, animation, blend)
    local track = context:getTrack(default.STATIC_TRACK_LINE, FORM_TRACK)
    context:runAnimation(animation, track, false, PLAY_ONCE_HOLD, blend)
end

function form.entry(this, context)
    this.formIsActive = context:getFireMode() == AUTO
    play(context, this.formIsActive and "torid_form_incarnon" or "torid_form_base", 0)
end

function form.update(this, context)
    local isActive = context:getFireMode() == AUTO
    if isActive ~= this.formIsActive then
        this.formIsActive = isActive
        play(context, isActive and "torid_form_enter" or "torid_form_exit", 0.08)
    end
end

function M:initialize(context)
    default.initialize(self, context)
    context:ensureTracksAmount(default.STATIC_TRACK_LINE, FORM_TRACK + 1)
end

function M:states()
    local states = default.states(self)
    table.insert(states, form)
    return states
end

return M
