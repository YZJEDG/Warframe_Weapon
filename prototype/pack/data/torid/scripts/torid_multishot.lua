local module = {}

function module.shoot(api)
    local consume = api:isShootingNeedConsumeAmmo()
    if api:getAttachment("MUZZLE") ~= "torid:split_chamber" then
        api:shootOnce(consume)
        return
    end

    local base = math.max(1, api:getGunIndex():getBulletData():getBulletAmount())
    local weighted = base * 19
    local count = math.floor(weighted / 10)
    if math.random(10) <= weighted % 10 then
        count = count + 1
    end

    -- TaCZ captures the multiplier before asking for bullet_amount.
    local previous = api:getCachedScriptData()
    api:cacheScriptData({toridBulletCount = count})
    local multiplier = api:getShotDamageMultiplier()
    api:setShotDamageMultiplier(multiplier * count / base)
    local success, failure = pcall(function() api:shootOnce(consume) end)
    api:cacheScriptData(previous)
    api:setShotDamageMultiplier(multiplier)
    if not success then
        error(failure)
    end
end

function module.modify_property(api, property, original)
    if property == "bullet_amount" then
        local shot = api:getCachedScriptData()
        if type(shot) == "table" and shot.toridBulletCount then
            return shot.toridBulletCount
        end
    end
    return original
end

return module
