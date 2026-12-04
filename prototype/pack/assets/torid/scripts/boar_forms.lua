local default = require("tacz_default_state_machine_v2")
local FORM_TRACK = default.static_track_top.value
local form = {}
local idle_state = setmetatable({}, {__index = default.main_track_states.idle})
local main_states = setmetatable({idle = idle_state}, {__index = default.main_track_states})
local M = setmetatable({main_track_states = main_states}, {__index = default})

local function read_incarnon(context)
    if context.isBoarIncarnon then
        local ok, val = pcall(function() return context:isBoarIncarnon() end)
        if ok then
            return val == true
        end
    end
    return false
end

function idle_state.transition(this, context, input)
    if input == INPUT_INSPECT and read_incarnon(context) then
        local track = context:getTrack(default.STATIC_TRACK_LINE, default.MAIN_TRACK)
        context:runAnimation("inspect_incarnon", track, false, PLAY_ONCE_STOP, 0.2)
        return this.main_track_states.inspect
    end
    return default.main_track_states.idle.transition(this, context, input)
end

local function play(context, animation, blend)
    local track = context:getTrack(default.STATIC_TRACK_LINE, FORM_TRACK)
    context:runAnimation(animation, track, false, PLAY_ONCE_HOLD, blend)
end

function form.entry(this, context)
    this.formIsActive = read_incarnon(context)
    play(context, this.formIsActive and "boar_form_incarnon" or "boar_form_base", 0)
end

function form.update(this, context)
    local isActive = read_incarnon(context)
    if isActive ~= this.formIsActive then
        this.formIsActive = isActive
        play(context, isActive and "boar_form_enter" or "boar_form_exit", 0.08)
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
